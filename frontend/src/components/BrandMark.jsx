import { GraduationCap } from 'lucide-react'

export default function BrandMark() {
  return (
    <div className="brand-mark">
      <span className="brand-mark__icon" aria-hidden="true">
        <GraduationCap size={22} strokeWidth={2.2} />
      </span>
      <span className="brand-mark__name">
        CampusConnect
        <span className="brand-mark__edition">University platform</span>
      </span>
    </div>
  )
}
