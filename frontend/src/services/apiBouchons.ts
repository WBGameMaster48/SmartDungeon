// Bouchons : les 8 routes simulées en mémoire, pour faire tourner le front sans back.
// Activés par VITE_MOCK=true dans .env.development. Un rechargement de page remet tout à zéro.
import type {
  ActionDto,
  ArcDto,
  Caracteristique,
  Caracteristiques,
  ConnexionDto,
  CreationDto,
  InscriptionDto,
  JetDto,
  JetonDto,
  JoueurDto,
  ObjetDto,
  PartieDto,
  PartieResumeDto,
  QuestionCreationDto,
  ReponseCreationDto,
  Resultat,
  SurvivantAleatoireDto,
  SurvivantGenere,
  TourDto,
} from '../types/api'
import type { ApiJeu, EcouteTour } from './apiHttp'
import { ErreurApi } from './erreurs'

// ---------- Outils ----------

const attendre = (ms: number) => new Promise((r) => setTimeout(r, ms))
const hasard = (min: number, max: number) => min + Math.floor(Math.random() * (max - min + 1))
const auHasard = <T,>(liste: readonly T[]): T => liste[Math.floor(Math.random() * liste.length)]
const copie = <T,>(valeur: T): T => structuredClone(valeur)
const ilYa = (minutes: number) => new Date(Date.now() - minutes * 60_000).toISOString()

/** Date de la dernière action de chaque partie (pour trier Mes parties) */
const dates = new Map<number, string>([[1, ilYa(25)], [2, ilYa(60 * 26)], [3, ilYa(60 * 24 * 4)]])

/** Retournements gardés secrets tant que l'arc n'est pas terminé (comme le ferait le back) */
const retournementsCaches = new Map<string, string>()

function arc(partieId: number, ordre: number, titre: string, statut: ArcDto['statut'], objectifs: [string, boolean][], retournement: string): ArcDto {
  retournementsCaches.set(`${partieId}-${ordre}`, retournement)
  return {
    ordre,
    titre,
    statut,
    retournement: statut === 'TERMINE' ? retournement : null,
    objectifs: objectifs.map(([libelle, atteint], i) => ({ ordre: i + 1, libelle, atteint })),
  }
}

function objet(nom: string, quantite = 1, description: string | null = null): ObjetDto {
  return { nom, description, quantite }
}

// ---------- Données de démo (mêmes personnages que les maquettes) ----------

const parties: PartieDto[] = [
  {
    id: 1,
    statut: 'EN_COURS',
    lieuActuel: 'Supermarché de Saint-Aubin',
    numeroTour: 12,
    queteFinale: 'Retrouver Hugo, ton petit frère, évacué par le convoi de l’hôpital.',
    survivant: {
      nom: 'Léa Marchand',
      histoire:
        'Infirmière aux urgences de Rouen. Le soir où les sirènes se sont tues, j’ai aidé à charger les patients dans le convoi de l’hôpital. Mon petit frère Hugo était dans le dernier camion.',
      pv: 14,
      pvMax: 20,
      caracteristiques: { FORCE: 1, AGILITE: 2, PERCEPTION: 3, SANG_FROID: 0 },
      etats: ['EPUISE'],
      inventaire: [objet('Bandages', 2), objet('Lampe torche'), objet('Pied-de-biche')],
    },
    arcs: [
      arc(1, 1, 'La radio du toit', 'TERMINE', [
        ['Monter sur le toit de la clinique', true],
        ['Réparer l’antenne', true],
        ['Capter un signal', true],
      ], 'La voix à la radio n’était pas celle d’un secouriste : un enregistrement tournait en boucle depuis des semaines. Mais il donnait l’itinéraire du convoi.'),
      arc(1, 2, 'Le convoi de l’hôpital', 'EN_COURS', [
        ['Retrouver la trace du convoi', true],
        ['Échapper à la chose de la réserve', true],
        ['Capter la fréquence du convoi', false],
      ], 'Le talkie ne crache pas un appel à l’aide : c’est le convoi lui-même qui guide les survivants vers le pont… et vers ce qui les y attend.'),
      arc(1, 3, 'Le pont de Caen', 'VERROUILLE', [
        ['Atteindre le pont', false],
        ['Traverser la zone des carcasses', false],
        ['Retrouver Hugo', false],
      ], 'Hugo est vivant. C’est lui qui tient la radio.'),
    ],
    tours: [
      {
        numero: 11,
        actionJoueur: 'Je force la porte du quai de livraison avec le pied-de-biche.',
        jet: { caracteristique: 'FORCE', de: 11, modificateur: 1, seuil: 12, total: 12, reussi: true, resultat: 'REUSSITE' },
        narration:
          'Le métal cède dans un grincement qui résonne dans tout le bâtiment. À l’intérieur, des rayonnages renversés, une odeur de lait tourné et, au sol, des traces de pneus qui mènent vers la réserve. Le convoi est passé par ici.',
        situation: 'Quelque chose a entendu le bruit. Des pas traînants approchent depuis la réserve.',
      },
      {
        numero: 12,
        actionJoueur: 'Je me plaque derrière les caisses renversées et je retiens mon souffle.',
        jet: { caracteristique: 'AGILITE', de: 13, modificateur: 2, seuil: 14, total: 15, reussi: true, resultat: 'REUSSITE' },
        narration:
          'Tu te plaques contre le métal froid. Les pas s’arrêtent à un mètre de toi — une respiration humide, presque un sifflement. Puis la chose repart vers la réserve en traînant un sac de toile. Dans le silence revenu, une lueur clignote sous la porte de service : un talkie-walkie abandonné grésille sur une fréquence que tu reconnais. Celle du convoi de l’hôpital.',
        situation: 'La porte de service est entrouverte. La réserve est plongée dans le noir. Que fais-tu ?',
      },
    ],
    choix: ['Ramasser le talkie', 'Fouiller la réserve', 'Fuir par le quai'],
  },
  {
    id: 2,
    statut: 'MORT',
    lieuActuel: 'Pont de Caen',
    numeroTour: 31,
    queteFinale: 'Rejoindre la zone de quarantaine de l’autre côté de l’Orne.',
    survivant: {
      nom: 'Marco Diaz',
      histoire: 'Chauffeur de bus scolaire. Il connaît chaque route de la région, et chaque raccourci.',
      pv: 0,
      pvMax: 18,
      caracteristiques: { FORCE: 2, AGILITE: 1, PERCEPTION: 0, SANG_FROID: 2 },
      etats: ['BLESSE', 'INFECTE'],
      inventaire: [objet('Fusée de détresse')],
    },
    arcs: [
      arc(2, 1, 'Le dépôt de bus', 'TERMINE', [['Trouver un bus en état', true], ['Faire le plein', true]], 'Le réservoir était plein : quelqu’un avait préparé ce bus pour fuir, et n’est jamais revenu le chercher.'),
      arc(2, 2, 'La traversée', 'EN_COURS', [['Atteindre le pont', true], ['Dégager le barrage', false], ['Traverser', false]], 'Le barrage n’a pas été posé pour retenir la horde, mais pour la canaliser.'),
      arc(2, 3, 'La zone sûre', 'VERROUILLE', [['Être accepté au poste de contrôle', false]], ''),
    ],
    tours: [
      {
        numero: 31,
        actionJoueur: 'Je cours vers l’autre rive en allumant la fusée de détresse.',
        jet: { caracteristique: 'AGILITE', de: 1, modificateur: 1, seuil: 13, total: 2, reussi: false, resultat: 'ECHEC_CRITIQUE' },
        narration:
          'Ton pied glisse sur l’asphalte trempé. La fusée roule, rouge, jusqu’au parapet. La horde se referme sur toi au milieu du pont. Avant que tout devienne noir, tu vois une lumière répondre, de l’autre côté de l’Orne : quelqu’un a vu ton signal.',
        situation: 'Marco Diaz est mort sur le pont de Caen.',
      },
    ],
  },
  {
    id: 3,
    statut: 'VICTOIRE',
    lieuActuel: 'Zone de quarantaine',
    numeroTour: 58,
    queteFinale: 'Conduire le groupe de l’école jusqu’à la zone sûre.',
    survivant: {
      nom: 'Inès Haddad',
      histoire: 'Professeure de physique. Le jour de la chute, elle a gardé sa classe enfermée dans le labo.',
      pv: 6,
      pvMax: 16,
      caracteristiques: { FORCE: 0, AGILITE: 1, PERCEPTION: 2, SANG_FROID: 3 },
      etats: ['AFFAME'],
      inventaire: [objet('Carte annotée'), objet('Radio à manivelle')],
    },
    arcs: [
      arc(3, 1, 'Le laboratoire', 'TERMINE', [['Barricader le labo', true]], 'Les élèves n’étaient pas les seuls survivants de l’école.'),
      arc(3, 2, 'La route des carrières', 'TERMINE', [['Trouver de l’eau', true], ['Semer les pillards', true]], 'Les pillards fuyaient eux aussi.'),
      arc(3, 3, 'La zone de quarantaine', 'TERMINE', [['Atteindre le poste de contrôle', true]], 'La zone tient encore. Les portes s’ouvrent.'),
    ],
    tours: [
      {
        numero: 58,
        actionJoueur: 'Je lève les mains et je parle aux gardes, calmement.',
        jet: { caracteristique: 'SANG_FROID', de: 17, modificateur: 3, seuil: 15, total: 20, reussi: true, resultat: 'REUSSITE' },
        narration:
          'Les canons des fusils s’abaissent un à un. Derrière toi, les douze élèves retiennent leur souffle. Puis la grille de la zone de quarantaine s’ouvre dans un grondement. Vous êtes arrivés.',
        situation: 'Quête accomplie.',
      },
    ],
  },
]

// ---------- Générateurs pour les tours simulés ----------

const MOTS_CLES: [Caracteristique, RegExp][] = [
  ['AGILITE', /(fui|cour|saut|esquiv|cach|discr|grimp|rampe|glisse)/i],
  ['FORCE', /(forc|pouss|frapp|enfonc|soulev|port|tir|cass|arrach|cogn)/i],
  ['PERCEPTION', /(fouill|observ|écout|ecout|regard|cherch|examin|ramass|inspect|écoute)/i],
]

function choisirCaracteristique(texte: string): Caracteristique {
  return MOTS_CLES.find(([, regex]) => regex.test(texte))?.[0] ?? 'SANG_FROID'
}

function lancer(caracteristiques: Caracteristiques, caracteristique: Caracteristique): JetDto {
  const de = hasard(1, 20)
  const modificateur = caracteristiques[caracteristique]
  const seuil = hasard(10, 15)
  const total = de + modificateur
  let resultat: Resultat = total >= seuil ? 'REUSSITE' : 'ECHEC'
  if (de === 1) resultat = 'ECHEC_CRITIQUE'
  if (de === 20) resultat = 'REUSSITE_CRITIQUE'
  const reussi = resultat === 'REUSSITE' || resultat === 'REUSSITE_CRITIQUE'
  return { caracteristique, de, modificateur, seuil, total, reussi, resultat }
}

const RECITS_REUSSITE = [
  'Ton geste est sûr, précis. Le silence qui suit est presque rassurant : pour une fois, la nuit semble te laisser passer.',
  'Tu t’y prends exactement comme il faut. Quelque part au-dessus de toi, un néon grésille puis s’éteint, mais rien ne bouge.',
  'Ça fonctionne. Ton cœur cogne encore, mais tu as gagné quelques précieuses secondes sur ce qui rôde dehors.',
]
const RECITS_ECHEC = [
  'Un bruit sec claque dans le noir : tu as été trop lent. Une douleur vive te traverse le bras, et quelque chose a maintenant ton odeur.',
  'Rien ne se passe comme prévu. Tu te râpes contre le métal rouillé et ton souffle trahit ta position.',
  'Raté. Un fracas de verre brisé résonne dans tout le bâtiment, et des grattements répondent, de plus en plus proches.',
]
const SITUATIONS = [
  'Une sirène lointaine se met à hurler, puis se tait d’un coup. Que fais-tu ?',
  'Le talkie grésille à nouveau, plus fort cette fois. Une voix murmure un nom que tu ne comprends pas. Que fais-tu ?',
  'La pluie acide redouble sur la tôle. Une ombre passe devant la vitre du quai. Que fais-tu ?',
  'Devant toi, un couloir obscur ; derrière toi, la porte que tu viens de franchir ne ferme plus. Que fais-tu ?',
]
const OBJETS = ['Boîte de conserve', 'Piles', 'Couteau suisse', 'Fusée de détresse', 'Antidouleurs', 'Corde']
const CHOIX = ['Fouiller les environs', 'Écouter à la porte', 'Se soigner', 'Avancer vers la lumière', 'Rebrousser chemin', 'Allumer la lampe torche']

function ajouterObjet(partie: PartieDto, nom: string) {
  const existant = partie.survivant.inventaire.find((o) => o.nom === nom)
  if (existant) existant.quantite++
  else partie.survivant.inventaire.push(objet(nom))
}

/** Valide le prochain objectif de l'arc en cours ; termine l'arc et déverrouille le suivant si besoin */
function avancerArc(partie: PartieDto): string | null {
  const enCours = partie.arcs.find((a) => a.statut === 'EN_COURS')
  if (!enCours) return null
  const prochain = enCours.objectifs.find((o) => !o.atteint)
  if (!prochain) return null
  prochain.atteint = true
  if (enCours.objectifs.every((o) => o.atteint)) {
    enCours.statut = 'TERMINE'
    enCours.retournement = retournementsCaches.get(`${partie.id}-${enCours.ordre}`) ?? 'Rien n’est plus comme avant.'
    const suivant = partie.arcs.find((a) => a.ordre === enCours.ordre + 1)
    if (suivant) suivant.statut = 'EN_COURS'
    else partie.statut = 'VICTOIRE'
  }
  return prochain.libelle
}

// Lu par une fonction : TypeScript ne voit pas que avancerArc() a pu changer le statut
const statutDe = (p: PartieDto) => p.statut

function trouverPartie(id: number): PartieDto {
  const partie = parties.find((p) => p.id === id)
  if (!partie) throw new ErreurApi(`Aucune partie n°${id}.`, 404)
  return partie
}

// ---------- Création du survivant (imite ce que fera qwen3:4b) ----------

/** Métiers reconnus dans l'histoire : ils donnent la caractéristique forte et un objet de départ */
const PROFILS: { motif: RegExp; fort: Caracteristique; raison: string; objet: string }[] = [
  { motif: /\b(infirmi(?:er|ère)|médecin|ambulanci(?:er|ère)|pharmacien(?:ne)?|aide-soignante?|sage-femme)\b/i, fort: 'PERCEPTION', raison: 'œil clinique', objet: 'Trousse de secours' },
  { motif: /\b(pompier|déménageur|bûcheron(?:ne)?|maçon|soldat|militaire|docker|boxeu(?:r|se))\b/i, fort: 'FORCE', raison: 'habitué à porter lourd', objet: 'Hache' },
  { motif: /\b(coursi(?:er|ère)|livreu(?:r|se)|athlète|coureu(?:r|se)|voleu(?:r|se)|gymnaste|danseu(?:r|se))\b/i, fort: 'AGILITE', raison: 'toujours en mouvement', objet: 'Vélo pliant' },
  { motif: /\b(professeur(?:e)?|négociat(?:eur|rice)|pilote|policier|policière|gendarme|psychologue|cheffe?)\b/i, fort: 'SANG_FROID', raison: 'garde la tête froide', objet: 'Carnet de notes' },
]

const JUSTIFICATIONS: Record<Caracteristique, [string, string, string]> = {
  FORCE: ['peu de muscle', 'tient la distance', 'porte sans faiblir'],
  AGILITE: ['un peu raide', 'réflexes vifs', 'se faufile partout'],
  PERCEPTION: ['souvent dans la lune', 'bon sens de l’observation', 'remarque tout'],
  SANG_FROID: ['à fleur de peau', 'garde son calme', 'imperturbable'],
}

const QUESTIONS: (QuestionCreationDto & { present: RegExp })[] = [
  {
    id: 'METIER',
    question: 'Que faisais-tu avant la chute ?',
    suggestions: ['Infirmière aux urgences', 'Pompier volontaire', 'Professeur de lycée'],
    present: new RegExp(`${PROFILS.map((p) => p.motif.source).join('|')}|j['’]étais|je suis|travaill|métier|étudiant|retraité`, 'i'),
  },
  {
    id: 'BUT',
    question: 'Qui ou quoi cherches-tu à retrouver ?',
    suggestions: ['Retrouver ma sœur', 'Rejoindre la zone de quarantaine', 'Trouver l’origine du signal radio'],
    present: /cherch|retrouv|rejoindre|protéger|venger|frère|sœur|soeur|fille|fils|mère|père|femme|mari|enfant/i,
  },
  {
    id: 'FORCE_FAIBLESSE',
    question: 'Quelle est ta plus grande force, et ta plus grande faiblesse ?',
    suggestions: ['Calme sous pression, mais têtu', 'Rapide et discret, mais peureux', 'Costaud, mais impulsif'],
    present: /peur|courag|calme|colère|têtu|prudent|impulsi|phobie|hanté|discret|maladroit|faiblesse/i,
  },
  {
    id: 'EQUIPEMENT',
    question: 'Qu’as-tu emporté en fuyant ?',
    suggestions: ['Une trousse de secours', 'Une batte de baseball', 'Une radio à manivelle'],
    present: /sac|emport|arme|couteau|lampe|trousse|batte|fusil|radio|avec moi/i,
  },
]

const majuscule = (texte: string) => texte.charAt(0).toUpperCase() + texte.slice(1)
/** « Retrouver ma sœur » devient « Retrouver ta sœur » : le MJ tutoie le joueur */
const tutoyer = (texte: string) => texte.replace(/\bma\b/gi, 'ta').replace(/\bmon\b/gi, 'ton').replace(/\bmes\b/gi, 'tes')

function reponseA(reponses: ReponseCreationDto[] | undefined, motif: RegExp): string | undefined {
  return reponses?.find((r) => motif.test(r.question) && r.reponse.trim())?.reponse.trim()
}

function genererSurvivant(histoire: string, reponses?: ReponseCreationDto[]): SurvivantGenere {
  const texte = [histoire, ...(reponses ?? []).map((r) => r.reponse)].join(' ')
  const profil = PROFILS.find((p) => p.motif.test(texte))

  // La caractéristique du métier vaut +3, les autres se partagent +2, +1 et 0
  const autres = CARACTERISTIQUES_ORDRE.filter((c) => c !== profil?.fort).sort(() => Math.random() - 0.5)
  const ordre = profil ? [profil.fort, ...autres] : autres
  const caracteristiques = {} as Caracteristiques
  ordre.forEach((c, i) => (caracteristiques[c] = [3, 2, 1, 0][i]))
  // Une peur ou un traumatisme dans l'histoire : le sang-froid tombe à 0
  if (/peur|panique|hanté|traumat|peureu/i.test(texte) && caracteristiques.SANG_FROID > 0) {
    const zero = CARACTERISTIQUES_ORDRE.find((c) => caracteristiques[c] === 0)!
    caracteristiques[zero] = caracteristiques.SANG_FROID
    caracteristiques.SANG_FROID = 0
  }

  const justifications: Partial<Record<Caracteristique, string>> = {}
  for (const c of CARACTERISTIQUES_ORDRE) {
    const v = caracteristiques[c]
    justifications[c] = c === profil?.fort ? profil.raison : JUSTIFICATIONS[c][v >= 3 ? 2 : v >= 1 ? 1 : 0]
  }

  const equipement = reponseA(reponses, /emport/i)
  const but = reponseA(reponses, /cherches/i)
  const proche = texte.match(/\b(?:mon|ma)\s+(?:petit\s+|petite\s+)?(frère|sœur|soeur|fils|fille|mari|femme|père|mère)\b/i)
  const feminin = proche && /^(sœur|soeur|fille|femme|mère)$/i.test(proche[1])

  return {
    caracteristiques,
    justifications,
    metier: profil ? majuscule(texte.match(profil.motif)![1].toLowerCase()) : null,
    inventaire: [
      'Lampe torche',
      profil?.objet ?? auHasard(OBJETS),
      equipement ? majuscule(equipement.replace(/^(une?|des|le|la|les)\s+/i, '')).slice(0, 40) : auHasard(['Bandages', 'Gourde', 'Pied-de-biche']),
    ],
    queteFinale: but
      ? majuscule(tutoyer(but.replace(/\.$/, ''))) + '.'
      : proche
        ? `Retrouver ${feminin ? 'ta' : 'ton'} ${proche[1].toLowerCase()}, perdu${feminin ? 'e' : ''} dans la chute.`
        : auHasard(['Rejoindre la zone de quarantaine de Caen avant l’hiver.', 'Trouver l’origine du signal radio qui émet depuis la côte.']),
  }
}

const CARACTERISTIQUES_ORDRE: Caracteristique[] = ['FORCE', 'AGILITE', 'PERCEPTION', 'SANG_FROID']

/** Survivants « au hasard » écrits à la main, avec des caractéristiques qui suivent leur histoire */
const SURVIVANTS_ALEATOIRES: SurvivantAleatoireDto[] = [
  {
    nom: 'Yanis Belkacem',
    histoire: 'Coursier à vélo dans les rues de Caen. Le jour de la chute, je livrais des médicaments à l’hôpital quand les sirènes ont commencé. Ma mère est restée seule à la ferme, près de Bayeux. Je connais chaque raccourci de la ville, mais je panique dès que je suis enfermé.',
    survivant: {
      metier: 'Coursier',
      caracteristiques: { FORCE: 1, AGILITE: 3, PERCEPTION: 2, SANG_FROID: 0 },
      justifications: { FORCE: 'sec mais endurant', AGILITE: 'roi des raccourcis', PERCEPTION: 'lit la rue', SANG_FROID: 'claustrophobe' },
      inventaire: ['Vélo pliant', 'Boîte de médicaments', 'Gourde'],
      queteFinale: 'Rejoindre ta mère, restée seule à la ferme près de Bayeux.',
    },
  },
  {
    nom: 'Martine Lefort',
    histoire: 'Garde forestière depuis trente ans dans la forêt de Cerisy. J’ai vu les animaux fuir trois jours avant tout le monde. Je ne cours plus aussi vite qu’avant, mais je repère une trace dans la boue à vingt mètres. Mon radio-émetteur capte encore un signal, venu de la côte.',
    survivant: {
      metier: 'Garde forestière',
      caracteristiques: { FORCE: 1, AGILITE: 0, PERCEPTION: 3, SANG_FROID: 2 },
      justifications: { FORCE: 'solide pour son âge', AGILITE: 'genoux fatigués', PERCEPTION: 'pisteuse hors pair', SANG_FROID: 'trente ans de forêt' },
      inventaire: ['Radio-émetteur', 'Jumelles', 'Couteau de chasse'],
      queteFinale: 'Trouver l’origine du signal radio qui émet depuis la côte.',
    },
  },
  {
    nom: 'Hugo Ferrand',
    histoire: 'Déménageur à Lisieux, le genre à porter un piano seul dans un escalier. Quand la ville est tombée, j’ai barricadé l’immeuble avec les voisins. Mon petit frère Théo était parti en colonie dans les Alpes. Je fonce d’abord et je réfléchis après, ce qui nous a déjà coûté cher.',
    survivant: {
      metier: 'Déménageur',
      caracteristiques: { FORCE: 3, AGILITE: 1, PERCEPTION: 0, SANG_FROID: 2 },
      justifications: { FORCE: 'porte un piano seul', AGILITE: 'lourd mais pas lent', PERCEPTION: 'fonce sans regarder', SANG_FROID: 'ne recule jamais' },
      inventaire: ['Sangles de déménagement', 'Barre à mine', 'Bandages'],
      queteFinale: 'Retrouver Théo, ton petit frère, parti en colonie dans les Alpes.',
    },
  },
  {
    nom: 'Chloé Marin',
    histoire: 'Négociatrice au GIGN pendant huit ans. Je sais faire baisser une arme avec trois phrases et un silence. Le soir de la chute, mon équipe a été envoyée à la zone de quarantaine de Caen et je n’ai plus jamais eu de nouvelles. Je ne supporte pas d’abandonner quelqu’un derrière moi.',
    survivant: {
      metier: 'Négociatrice',
      caracteristiques: { FORCE: 1, AGILITE: 2, PERCEPTION: 0, SANG_FROID: 3 },
      justifications: { FORCE: 'entraînement de base', AGILITE: 'réflexes d’intervention', PERCEPTION: 'trop dans l’humain', SANG_FROID: 'parle face aux armes' },
      inventaire: ['Talkie-walkie', 'Lampe tactique', 'Menottes'],
      queteFinale: 'Rejoindre ton équipe, envoyée à la zone de quarantaine de Caen.',
    },
  },
  {
    nom: 'Samuel Okafor',
    histoire: 'Doctorant en chimie à l’université de Rouen. J’étais au labo quand tout a commencé, et j’ai compris avant les autres que l’eau du réseau était contaminée. Je suis maladroit de mes mains mais rien ne m’échappe. Ma directrice de thèse travaillait sur un antidote : ses notes sont quelque part.',
    survivant: {
      metier: 'Chimiste',
      caracteristiques: { FORCE: 0, AGILITE: 1, PERCEPTION: 3, SANG_FROID: 2 },
      justifications: { FORCE: 'rat de laboratoire', AGILITE: 'maladroit', PERCEPTION: 'rien ne lui échappe', SANG_FROID: 'méthodique' },
      inventaire: ['Pastilles de purification', 'Carnet de labo', 'Masque filtrant'],
      queteFinale: 'Retrouver les notes de ta directrice de thèse sur l’antidote.',
    },
  },
  {
    nom: 'Inès Carpentier',
    histoire: 'Mécanicienne dans un garage de Falaise, fille d’un pilote de rallye. Je démonte un moteur les yeux fermés et je conduis n’importe quoi qui a des roues. Mon père a disparu en allant chercher du carburant. J’ai peur du noir depuis toute petite, et le noir, maintenant, il y en a partout.',
    survivant: {
      metier: 'Mécanicienne',
      caracteristiques: { FORCE: 2, AGILITE: 3, PERCEPTION: 1, SANG_FROID: 0 },
      justifications: { FORCE: 'bras de garagiste', AGILITE: 'pilote dans le sang', PERCEPTION: 'à l’oreille du moteur', SANG_FROID: 'peur du noir' },
      inventaire: ['Caisse à outils', 'Jerrican vide', 'Clé à molette'],
      queteFinale: 'Retrouver ton père, disparu en allant chercher du carburant.',
    },
  },
]
let dernierAleatoire = -1

function resumer(p: PartieDto): PartieResumeDto {
  const arcAffiche = p.arcs.find((a) => a.statut === 'EN_COURS') ?? [...p.arcs].reverse().find((a) => a.statut === 'TERMINE') ?? null
  const dernierTour = p.tours.at(-1)
  return {
    id: p.id,
    nomSurvivant: p.survivant.nom,
    lieuActuel: p.lieuActuel,
    numeroTour: p.numeroTour,
    statut: p.statut,
    pv: p.survivant.pv,
    pvMax: p.survivant.pvMax,
    arc: arcAffiche && {
      ordre: arcAffiche.ordre,
      titre: arcAffiche.titre,
      objectifsAtteints: arcAffiche.objectifs.filter((o) => o.atteint).length,
      objectifsTotal: arcAffiche.objectifs.length,
    },
    derniereNarration: dernierTour?.narration ?? null,
    dateDerniereAction: dates.get(p.id) ?? ilYa(60),
  }
}

// ---------- Les 8 routes simulées ----------

export const apiBouchons: ApiJeu = {
  async inscrire(dto: InscriptionDto): Promise<JoueurDto> {
    await attendre(500)
    return { id: hasard(10, 999), pseudo: dto.pseudo, email: dto.email }
  },

  async connecter(dto: ConnexionDto): Promise<JetonDto> {
    await attendre(500)
    if (!dto.identifiant.trim() || !dto.motDePasse) throw new ErreurApi('Identifiant ou mot de passe incorrect.', 401)
    return { jeton: `bouchon-${crypto.randomUUID()}`, pseudo: dto.identifiant.split('@')[0] }
  },

  async listerParties() {
    await attendre(400)
    return [...parties]
      .sort((a, b) => (dates.get(b.id) ?? '').localeCompare(dates.get(a.id) ?? ''))
      .map(resumer)
  },

  async questionsCreation(dto: CreationDto) {
    await attendre(1500)
    const texte = `${dto.histoire} ${(dto.reponses ?? []).map((r) => r.reponse).join(' ')}`
    const questions = QUESTIONS.filter((q) => !q.present.test(texte))
      .slice(0, 3)
      .map(({ id, question, suggestions }) => ({ id, question, suggestions }))
    return { complet: questions.length === 0, questions }
  },

  async survivantAleatoire() {
    await attendre(2500)
    let i = hasard(0, SURVIVANTS_ALEATOIRES.length - 1)
    if (i === dernierAleatoire) i = (i + 1) % SURVIVANTS_ALEATOIRES.length // jamais deux fois le même d'affilée
    dernierAleatoire = i
    return copie(SURVIVANTS_ALEATOIRES[i])
  },

  async apercuSurvivant(dto: CreationDto) {
    await attendre(1800)
    return genererSurvivant(dto.histoire, dto.reponses)
  },

  async creerPartie(dto: CreationDto) {
    await attendre(2200)
    const genere = dto.survivant ?? genererSurvivant(dto.histoire, dto.reponses)
    const id = Math.max(...parties.map((p) => p.id)) + 1
    const lieu = auHasard(['Gare de Lisieux', 'Clinique des Tilleuls', 'Station-service de la D613'])
    const partie: PartieDto = {
      id,
      statut: 'EN_COURS',
      lieuActuel: lieu,
      numeroTour: 0,
      queteFinale: genere.queteFinale,
      survivant: {
        nom: dto.nom,
        histoire: dto.histoire,
        pv: 20,
        pvMax: 20,
        caracteristiques: genere.caracteristiques,
        etats: [],
        inventaire: genere.inventaire.map((nom) => objet(nom)),
      },
      arcs: [
        arc(id, 1, 'Le premier abri', 'EN_COURS', [['Trouver un abri pour la nuit', false], ['Réunir des provisions', false], ['Capter un signal', false]], 'L’abri n’était pas vide : quelqu’un y vivait encore il y a quelques heures.'),
        arc(id, 2, 'La route', 'VERROUILLE', [['Trouver un véhicule', false], ['Quitter la ville', false]], 'La route est surveillée.'),
        arc(id, 3, 'Le dernier signal', 'VERROUILLE', [['Atteindre l’émetteur', false]], 'Le signal vient de toi.'),
      ],
      tours: [
        {
          numero: 0,
          actionJoueur: null,
          jet: null,
          narration: `${lieu}. La nuit tombe sur ce qui reste de la ville et la pluie acide ronge déjà les carcasses de voitures. ${dto.nom}, tu n’as plus que ce que tu portes sur toi, et une certitude : ici, il ne faut pas rester.`,
          situation: 'Des grattements résonnent derrière le rideau de fer, sur ta gauche. Que fais-tu ?',
        },
      ],
      choix: ['Fouiller les environs', 'Écouter à la porte', 'Chercher une sortie'],
    }
    parties.push(partie)
    dates.set(id, new Date().toISOString())
    return copie(partie)
  },

  async recupererPartie(id: number) {
    await attendre(400)
    return copie(trouverPartie(id))
  },

  async jouerTour(id: number, dto: ActionDto): Promise<TourDto> {
    const partie = trouverPartie(id)
    if (partie.statut !== 'EN_COURS') throw new ErreurApi('Cette partie est terminée.', 400)
    if (!dto.texte.trim()) throw new ErreurApi('L’action ne peut pas être vide.', 400)
    await attendre(hasard(1500, 2600)) // le temps de « réflexion » du MJ

    const s = partie.survivant
    const jet = lancer(s.caracteristiques, choisirCaracteristique(dto.texte))
    let narration = auHasard(jet.reussi ? RECITS_REUSSITE : RECITS_ECHEC)

    if (jet.reussi) {
      if (jet.resultat === 'REUSSITE_CRITIQUE' || Math.random() < 0.6) {
        const objectif = avancerArc(partie)
        if (objectif) narration += ` Tu as avancé : « ${objectif} », c’est fait.`
        if (statutDe(partie) === 'VICTOIRE') {
          narration += ' Au bout de la route, les projecteurs de la zone sûre s’allument. Ta quête est accomplie.'
        }
      }
      if (Math.random() < 0.3) {
        const trouve = auHasard(OBJETS)
        ajouterObjet(partie, trouve)
        narration += ` Au passage, tu récupères : ${trouve.toLowerCase()}.`
      }
    } else {
      const degats = jet.resultat === 'ECHEC_CRITIQUE' ? 5 : hasard(2, 4)
      s.pv = Math.max(0, s.pv - degats)
      if (!s.etats.includes('BLESSE')) s.etats.push('BLESSE')
      narration += ` Tu perds ${degats} PV.`
      if (s.pv === 0) {
        partie.statut = 'MORT'
        narration = 'Tes jambes ne te portent plus. Le froid monte, la pluie s’arrête, et la dernière chose que tu entends est le grésillement du talkie, quelque part dans le noir.'
      }
    }

    partie.numeroTour++
    const statut = statutDe(partie)
    const situation =
      statut === 'MORT' ? `${s.nom} n’a pas survécu.`
        : statut === 'VICTOIRE' ? 'Quête accomplie.'
          : auHasard(SITUATIONS)
    partie.tours.push({ numero: partie.numeroTour, actionJoueur: dto.texte, jet, narration, situation })
    partie.choix = statut === 'EN_COURS' ? [...CHOIX].sort(() => Math.random() - 0.5).slice(0, 3) : []
    dates.set(id, new Date().toISOString())

    return copie({
      numero: partie.numeroTour,
      actionJoueur: dto.texte,
      narration,
      situation,
      jet,
      survivant: s,
      arcs: partie.arcs,
      statut: partie.statut,
      choix: partie.choix,
    })
  },

  // Simule le streaming : le jet d'abord, puis le récit mot à mot
  async jouerTourEnFlux(id: number, dto: ActionDto, ecoute: EcouteTour = {}): Promise<TourDto> {
    const tour = await apiBouchons.jouerTour(id, dto)
    if (tour.jet) ecoute.onJet?.(tour.jet)
    await attendre(500)
    for (const mot of tour.narration.match(/\S+\s*/g) ?? []) {
      ecoute.onMorceau?.(mot)
      await attendre(45)
    }
    return tour
  },

  async abandonnerPartie(id: number) {
    await attendre(400)
    const partie = trouverPartie(id)
    if (partie.statut === 'EN_COURS') partie.statut = 'ABANDONNEE'
  },
}
