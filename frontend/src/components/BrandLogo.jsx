import logoDark from '../assets/logo-dark.png';
import logoLight from '../assets/logo-light.png';
import { useTheme } from '../hooks/useTheme';

/**
 * Renders the official MAFIOSO Study Abroad & Visa logo, adapting cleanly to
 * light and dark themes or explicit dark surfaces (such as the site footer).
 */
export function BrandLogo({
  variant = 'auto',
  size = 'navbar',
  className = '',
  alt = 'MAFIOSO — Study Abroad & Visa',
}) {
  const { theme } = useTheme();
  const useDarkSurfaceLogo = variant === 'dark' || (variant === 'auto' && theme.mode === 'dark');
  const src = useDarkSurfaceLogo ? logoDark : logoLight;

  const sizeClass = size ? ` brand-logo-${size}` : '';
  const extraClass = className ? ` ${className}` : '';

  return (
    <img
      src={src}
      alt={alt}
      width={770}
      height={188}
      className={`brand-logo${sizeClass}${extraClass}`}
      decoding="async"
    />
  );
}
