/** Barre de points de vie : orange, puis rouge sous 30 % */
export default function BarrePv({ pv, pvMax }: { pv: number; pvMax: number }) {
  const pourcentage = pvMax > 0 ? Math.max(0, Math.min(100, (pv / pvMax) * 100)) : 0
  return (
    <div
      className="barre-pv"
      role="meter"
      aria-label="Points de vie"
      aria-valuemin={0}
      aria-valuemax={pvMax}
      aria-valuenow={pv}
      aria-valuetext={`${pv} sur ${pvMax}`}
    >
      <div className={pourcentage < 30 ? 'barre-pv-niveau critique' : 'barre-pv-niveau'} style={{ width: `${pourcentage}%` }} />
    </div>
  )
}
