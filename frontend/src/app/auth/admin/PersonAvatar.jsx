import { initials } from './accessLabels'

/** The initials of a person in a round tile (decorative: the name is always written beside). */
export default function PersonAvatar({ name, size = 'md' }) {
  const box = size === 'lg' ? 'size-12 text-base' : 'size-9 text-xs'
  return (
    <span aria-hidden="true" className={`flex shrink-0 items-center justify-center rounded-pill bg-primary-tint font-semibold text-primary ${box}`}>
      {initials(name)}
    </span>
  )
}
