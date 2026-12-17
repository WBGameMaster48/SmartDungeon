import type { QuestionCreationDto } from '../../types/api'

interface QuestionsMJProps {
  questions: QuestionCreationDto[]
  reponses: Record<string, string>
  onRepondre: (id: string, reponse: string) => void
  desactive: boolean
}

/** Les questions du MJ sur ce qui manque à l'histoire, avec ses idées cliquables */
export default function QuestionsMJ({ questions, reponses, onRepondre, desactive }: QuestionsMJProps) {
  return (
    <div className="questions-mj">
      {questions.map((q, i) => (
        <div key={q.id} className="question-mj panneau">
          <label htmlFor={`question-${q.id}`} className="question-mj-intitule">
            <span className="mono">{i + 1}.</span> {q.question}
          </label>
          {q.suggestions.length > 0 && (
            <div className="question-mj-idees" role="group" aria-label="Idées du MJ">
              {q.suggestions.map((idee) => (
                <button
                  key={idee}
                  type="button"
                  className={reponses[q.id] === idee ? 'choisie' : undefined}
                  aria-pressed={reponses[q.id] === idee}
                  onClick={() => onRepondre(q.id, idee)}
                  disabled={desactive}
                >
                  {idee}
                </button>
              ))}
            </div>
          )}
          <input
            id={`question-${q.id}`}
            type="text"
            maxLength={200}
            placeholder="Ta réponse, avec tes mots…"
            value={reponses[q.id] ?? ''}
            onChange={(e) => onRepondre(q.id, e.target.value)}
            disabled={desactive}
          />
        </div>
      ))}
    </div>
  )
}
