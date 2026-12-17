package com.smartdungeon.controller;

import com.smartdungeon.config.AuthIntercepteur;
import com.smartdungeon.dto.ActionDto;
import com.smartdungeon.dto.CreationDto;
import com.smartdungeon.dto.ErreurFlux;
import com.smartdungeon.dto.JetDto;
import com.smartdungeon.dto.MorceauNarration;
import com.smartdungeon.dto.PartieDto;
import com.smartdungeon.dto.PartieResumeDto;
import com.smartdungeon.dto.QuestionsCreation;
import com.smartdungeon.dto.SurvivantAleatoire;
import com.smartdungeon.dto.SurvivantGenere;
import com.smartdungeon.dto.TourDto;
import com.smartdungeon.exception.ErreurJeu;
import com.smartdungeon.exception.ErreursIA;
import com.smartdungeon.service.CreationService;
import com.smartdungeon.service.PartieService;
import com.smartdungeon.service.TourService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutorService;

/**
 * Routes des parties (toutes demandent le jeton : voir AuthIntercepteur).
 * L'id du joueur connecté arrive par @RequestAttribute("joueurId").
 */
@RestController
@RequestMapping("/api/parties")
public class PartieController {

    private static final Logger log = LoggerFactory.getLogger(PartieController.class);
    private static final long DUREE_MAX_FLUX_MS = 5 * 60 * 1000;

    private final PartieService partieService;
    private final CreationService creationService;
    private final TourService tourService;
    private final ErreursIA erreursIA;
    private final ExecutorService executeurTours;

    public PartieController(PartieService partieService, CreationService creationService, TourService tourService,
                            ErreursIA erreursIA, ExecutorService executeurTours) {
        this.partieService = partieService;
        this.creationService = creationService;
        this.tourService = tourService;
        this.erreursIA = erreursIA;
        this.executeurTours = executeurTours;
    }

    /** Route 3 : mes parties, de la plus récente à la plus ancienne. */
    @GetMapping
    public List<PartieResumeDto> lister(@RequestAttribute(AuthIntercepteur.ATTRIBUT_JOUEUR) Long joueurId) {
        return partieService.lister(joueurId);
    }

    /** Route 9 : le MJ pose 0 à 3 questions pour compléter l'histoire. */
    @PostMapping("/questions")
    public QuestionsCreation questions(@Valid @RequestBody CreationDto dto) {
        return creationService.questions(dto);
    }

    /** Route 10 : un survivant au hasard. */
    @PostMapping("/aleatoire")
    public SurvivantAleatoire aleatoire() {
        return creationService.aleatoire();
    }

    /** Route 4 : aperçu du survivant, rien n'est sauvegardé. */
    @PostMapping("/apercu")
    public SurvivantGenere apercu(@Valid @RequestBody CreationDto dto) {
        return creationService.apercu(dto);
    }

    /** Route 5 : crée la partie (survivant de l'aperçu + scénario généré par le MJ). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PartieDto creer(@RequestAttribute(AuthIntercepteur.ATTRIBUT_JOUEUR) Long joueurId,
                           @Valid @RequestBody CreationDto dto) {
        return creationService.creer(joueurId, dto);
    }

    /** Route 6 : état complet d'une partie. */
    @GetMapping("/{id}")
    public PartieDto recuperer(@RequestAttribute(AuthIntercepteur.ATTRIBUT_JOUEUR) Long joueurId,
                               @PathVariable Long id) {
        return partieService.recuperer(joueurId, id);
    }

    /** Route 7 : joue un tour, réponse complète d'un coup. */
    @PostMapping("/{id}/tours")
    public TourDto jouerTour(@RequestAttribute(AuthIntercepteur.ATTRIBUT_JOUEUR) Long joueurId,
                             @PathVariable Long id, @Valid @RequestBody ActionDto dto) {
        return tourService.jouer(joueurId, id, dto.texte(), TourService.EcouteurTour.AUCUN);
    }

    /**
     * Route 7 en streaming (Server-Sent Events) : c'est celle qu'utilise l'écran de jeu.
     * Événements, dans l'ordre :
     * - "jet"     : le JetDto, dès que Java a lancé le dé (avant que l'IA écrive)
     * - "morceau" : { "texte": "..." }, le récit au fur et à mesure qu'Ollama l'écrit
     * - "tour"    : le TourDto final, comme la route 7
     * - "erreur"  : { "message": "..." } si quelque chose échoue en route
     */
    @PostMapping(value = "/{id}/tours/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter jouerTourEnFlux(@RequestAttribute(AuthIntercepteur.ATTRIBUT_JOUEUR) Long joueurId,
                                      @PathVariable Long id, @Valid @RequestBody ActionDto dto) {
        tourService.verifierJouable(joueurId, id); // 404 / 400 avant d'ouvrir le flux
        SseEmitter flux = new SseEmitter(DUREE_MAX_FLUX_MS);
        executeurTours.execute(() -> {
            try {
                TourDto tour = tourService.jouer(joueurId, id, dto.texte(), new TourService.EcouteurTour() {
                    @Override
                    public void jet(JetDto jet) {
                        envoyer(flux, "jet", jet);
                    }

                    @Override
                    public void morceau(String texte) {
                        envoyer(flux, "morceau", new MorceauNarration(texte));
                    }
                });
                envoyer(flux, "tour", tour);
            } catch (RuntimeException e) {
                log.warn("Tour de la partie {} interrompu : {}", id, e.toString());
                String message = e instanceof ErreurJeu ? e.getMessage() : erreursIA.messagePourJoueur(e);
                envoyer(flux, "erreur", new ErreurFlux(message));
            } finally {
                flux.complete();
            }
        });
        return flux;
    }

    /** Route 8 : abandon, la partie passe à ABANDONNEE. */
    @PostMapping("/{id}/abandon")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void abandonner(@RequestAttribute(AuthIntercepteur.ATTRIBUT_JOUEUR) Long joueurId,
                           @PathVariable Long id) {
        partieService.abandonner(joueurId, id);
    }

    /** Si le joueur a fermé la page, l'envoi échoue : le tour se termine et s'enregistre quand même. */
    private static void envoyer(SseEmitter flux, String evenement, Object donnees) {
        try {
            flux.send(SseEmitter.event().name(evenement).data(donnees, MediaType.APPLICATION_JSON));
        } catch (IOException | IllegalStateException e) {
            log.debug("Événement {} non envoyé (page fermée ?)", evenement);
        }
    }
}
