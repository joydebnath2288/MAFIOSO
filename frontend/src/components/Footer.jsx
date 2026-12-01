import { Link } from 'react-router-dom';
import { env } from '../config/env';
import { BrandLogo } from './BrandLogo';

export function Footer() {
  return (
    <footer className="site-footer-expanded">
      <div className="container">
        <div className="footer-grid">
          <div className="footer-brand-col">
            <div className="footer-brand-title">
              <Link to="/" className="footer-brand-link" aria-label="MAFIOSO Home">
                <BrandLogo variant="dark" size="footer" alt="MAFIOSO — Study Abroad & Visa" />
              </Link>
            </div>
            <p className="footer-brand-desc">
              Specialized international education consultancy guiding Bangladeshi students toward
              undergraduate (BSc) and postgraduate (MSc) admissions across the United Kingdom.
            </p>
          </div>

          <div>
            <div className="footer-col-title">Navigation</div>
            <ul className="footer-link-list">
              <li>
                <Link to="/" className="footer-link">Home</Link>
              </li>
              <li>
                <Link to="/about" className="footer-link">About Us</Link>
              </li>
              <li>
                <Link to="/services" className="footer-link">Our Services</Link>
              </li>
              <li>
                <Link to="/study-in-uk" className="footer-link">Study in the UK</Link>
              </li>
              <li>
                <Link to="/universities" className="footer-link">Universities & Courses</Link>
              </li>
              <li>
                <Link to="/scholarships" className="footer-link">Scholarships</Link>
              </li>
              <li>
                <Link to="/contact" className="footer-link">Contact & Inquiries</Link>
              </li>
            </ul>
          </div>

          <div>
            <div className="footer-col-title">Admissions & Guidance</div>
            <ul className="footer-link-list">
              <li>
                <Link to="/services" className="footer-link">Academic Evaluation</Link>
              </li>
              <li>
                <Link to="/services" className="footer-link">University Selection</Link>
              </li>
              <li>
                <Link to="/services" className="footer-link">Admission Guidance</Link>
              </li>
              <li>
                <Link to="/services" className="footer-link">Visa & CAS Guidance</Link>
              </li>
              <li>
                <Link to="/services" className="footer-link">Pre-Departure Briefing</Link>
              </li>
            </ul>
          </div>

          <div>
            <div className="footer-col-title">Portal Access</div>
            <ul className="footer-link-list">
              <li>
                <Link to="/login" className="footer-link">Sign In</Link>
              </li>
              <li>
                <Link to="/register" className="footer-link">Create Student Account</Link>
              </li>
              <li>
                <Link to="/health" className="footer-link">System Health</Link>
              </li>
            </ul>
          </div>
        </div>

        <div className="footer-bottom-row">
          <div className="footer-disclaimer">
            MAFIOSO provides professional educational advisory and application guidance. We do not
            issue visas, guarantee university acceptance, or act as an immigration authority. Official
            admission decisions rest solely with UK educational institutions.
          </div>
          <div>
            &copy; {new Date().getFullYear()} {env.appName}. All rights reserved.
          </div>
        </div>
      </div>
    </footer>
  );
}
