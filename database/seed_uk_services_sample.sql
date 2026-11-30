-- =============================================================================
-- MAFIOSO Sample UK Study Services Data (Preview / Testing Dataset)
-- Idempotent script adding sample universities, courses, scholarships, and
-- accommodation guides without fabricating institutional partnerships.
-- =============================================================================

INSERT INTO universities (
    name, city, region, country, official_source_url,
    overview, entry_requirements_summary, tuition_range_gbp, status, last_verified_at
) VALUES
    (
        'University of Manchester',
        'Manchester',
        'North West England',
        'UK',
        'https://www.manchester.ac.uk/',
        'Public Russell Group research university in Manchester offering a wide range of undergraduate (BSc) and postgraduate (MSc) programmes across engineering, computing, business, and sciences.',
        'BSc: A-Levels (AAA-ABB) or recognized International Foundation Year after HSC. MSc: Accredited 4-year Bachelor degree with strong CGPA (typically 3.0-3.3+/4.0) plus IELTS 6.5-7.0.',
        '£24,000 - £36,000 / year',
        'ACTIVE',
        CURRENT_TIMESTAMP
    ),
    (
        'University of Leeds',
        'Leeds',
        'Yorkshire and the Humber',
        'UK',
        'https://www.leeds.ac.uk/',
        'Major Russell Group university in Leeds known for computer science, data analytics, engineering, and business programmes with a large international student community.',
        'BSc: A-Levels or approved foundation pathway. MSc: 4-year Honours Bachelor degree from a recognized Bangladeshi university; IELTS 6.5 overall with 6.0 in each component.',
        '£23,500 - £33,000 / year',
        'ACTIVE',
        CURRENT_TIMESTAMP
    ),
    (
        'University of Glasgow',
        'Glasgow',
        'Scotland',
        'UK',
        'https://www.gla.ac.uk/',
        'Historic Scottish Russell Group university offering 4-year Scottish BSc degrees and 1-year taught MSc programmes across computing, biomedical sciences, and engineering.',
        'BSc: 4-year Scottish honours structure; A-Levels or foundation entry. MSc: Strong 4-year Bachelor degree and IELTS 6.5 overall.',
        '£24,500 - £34,500 / year',
        'ACTIVE',
        CURRENT_TIMESTAMP
    ),
    (
        'University of Birmingham',
        'Birmingham',
        'West Midlands',
        'UK',
        'https://www.birmingham.ac.uk/',
        'Campus-based Russell Group university in Edgbaston, Birmingham with strong programmes in artificial intelligence, software engineering, finance, and public health.',
        'BSc: A-Levels or Birmingham Foundation Academy. MSc: Recognized 4-year Bachelor degree (typically 60%+ / CGPA 3.0+) and IELTS 6.5.',
        '£23,000 - £32,500 / year',
        'ACTIVE',
        CURRENT_TIMESTAMP
    ),
    (
        'Queen Mary University of London',
        'London',
        'Greater London',
        'UK',
        'https://www.qmul.ac.uk/',
        'Russell Group research university located in Mile End, East London, offering self-contained campus living alongside access to London''s technology and finance sectors.',
        'BSc: A-Levels or International Science and Engineering Foundation Programme. MSc: Recognized 4-year Bachelor degree and IELTS 6.5 overall.',
        '£25,000 - £33,500 / year',
        'ACTIVE',
        CURRENT_TIMESTAMP
    )
ON DUPLICATE KEY UPDATE
    city = VALUES(city),
    region = VALUES(region),
    official_source_url = VALUES(official_source_url),
    overview = VALUES(overview),
    entry_requirements_summary = VALUES(entry_requirements_summary),
    tuition_range_gbp = VALUES(tuition_range_gbp),
    status = VALUES(status),
    last_verified_at = CURRENT_TIMESTAMP;

-- Sample Courses (insert if not already present by university + course_name + degree_level)
INSERT INTO courses (
    university_id, course_name, degree_level, subject_area, duration, intake_months,
    tuition_fee_gbp, ielts_requirement, academic_requirement, official_source_url, status, last_verified_at
)
SELECT u.id, v.course_name, v.degree_level, v.subject_area, v.duration, v.intake_months,
       v.tuition_fee_gbp, v.ielts_requirement, v.academic_requirement, v.official_source_url, 'ACTIVE', CURRENT_TIMESTAMP
FROM universities u
JOIN (
    SELECT 'University of Manchester' AS uni_name, 'MSc Data Science' AS course_name, 'MSC' AS degree_level,
           'Computer Science & Data' AS subject_area, '1 Year' AS duration, 'September' AS intake_months,
           33000.00 AS tuition_fee_gbp, '7.0 overall (6.5 min)' AS ielts_requirement,
           'First-class or strong upper second-class honours Bachelor degree in a quantitative discipline.' AS academic_requirement,
           'https://www.manchester.ac.uk/study/masters/courses/list/' AS official_source_url
    UNION ALL
    SELECT 'University of Manchester', 'BSc Computer Science', 'BSC',
           'Computer Science & Data', '3 Years', 'September',
           32500.00, '6.5 overall (6.0 min)',
           'A-Levels A*AA including Mathematics, or equivalent approved foundation qualification.',
           'https://www.manchester.ac.uk/study/undergraduate/courses/'
    UNION ALL
    SELECT 'University of Leeds', 'MSc Advanced Computer Science', 'MSC',
           'Computer Science & Data', '1 Year', 'September',
           31000.00, '6.5 overall (6.0 min)',
           '4-year Bachelor degree in Computer Science or Software Engineering with strong programming background.',
           'https://courses.leeds.ac.uk/'
    UNION ALL
    SELECT 'University of Leeds', 'BSc Civil and Structural Engineering', 'BSC',
           'Engineering', '3 Years', 'September',
           29750.00, '6.0 overall (5.5 min)',
           'A-Levels AAA-AAB including Mathematics and Physics/Chemistry, or Leeds International Foundation Year.',
           'https://courses.leeds.ac.uk/'
    UNION ALL
    SELECT 'University of Glasgow', 'MSc Software Development', 'MSC',
           'Computer Science & Data', '1 Year', 'September',
           31800.00, '6.5 overall (6.0 min)',
           '4-year Honours Bachelor degree (CGPA 3.0+ equivalent) for conversion into software development.',
           'https://www.gla.ac.uk/postgraduate/taught/'
    UNION ALL
    SELECT 'University of Glasgow', 'BSc Biomedical Engineering', 'BSC',
           'Engineering', '4 Years', 'September',
           30240.00, '6.5 overall (6.0 min)',
           'A-Levels AAB-ABB including Mathematics and a science subject, or recognized foundation year.',
           'https://www.gla.ac.uk/undergraduate/degrees/'
    UNION ALL
    SELECT 'University of Birmingham', 'MSc Artificial Intelligence and Machine Learning', 'MSC',
           'Artificial Intelligence', '1 Year', 'September',
           31500.00, '6.5 overall (6.0 min)',
           '4-year Bachelor degree in Computing, Mathematics, or Engineering with solid programming skills.',
           'https://www.birmingham.ac.uk/study/postgraduate/taught'
    UNION ALL
    SELECT 'University of Birmingham', 'BSc Accounting and Finance', 'BSC',
           'Business & Finance', '3 Years', 'September',
           25860.00, '6.5 overall (6.0 min)',
           'A-Levels AAB or recognized foundation pathway with strong quantitative GCSE/SSC/HSC Mathematics.',
           'https://www.birmingham.ac.uk/study/undergraduate/courses'
    UNION ALL
    SELECT 'Queen Mary University of London', 'MSc Business Analytics', 'MSC',
           'Business & Finance', '1 Year', 'September, January',
           29950.00, '6.5 overall (6.0 min)',
           '4-year Bachelor degree in a quantitative, business, or analytical field.',
           'https://www.qmul.ac.uk/postgraduate/taught/coursefinder/'
    UNION ALL
    SELECT 'Queen Mary University of London', 'BSc Computer Science', 'BSC',
           'Computer Science & Data', '3 Years', 'September',
           28350.00, '6.5 overall (5.5 min)',
           'A-Levels AAB including Mathematics, or QMUL Science and Engineering Foundation Programme.',
           'https://www.qmul.ac.uk/undergraduate/coursefinder/'
) v ON u.name = v.uni_name
WHERE NOT EXISTS (
    SELECT 1 FROM courses c
    WHERE c.university_id = u.id
      AND c.course_name = v.course_name
      AND c.degree_level = v.degree_level
);

-- Sample Scholarships (national + university-linked)
INSERT INTO scholarships (
    university_id, title, provider, degree_level, funding_type, amount_summary,
    eligibility_summary, application_deadline, official_source_url, status, last_verified_at
)
SELECT
    (SELECT id FROM universities WHERE name = v.uni_name LIMIT 1),
    v.title, v.provider, v.degree_level, v.funding_type, v.amount_summary,
    v.eligibility_summary, v.application_deadline, v.official_source_url, 'ACTIVE', CURRENT_TIMESTAMP
FROM (
    SELECT NULL AS uni_name,
           'Chevening Scholarships (UK Government)' AS title,
           'UK Foreign, Commonwealth & Development Office (FCDO)' AS provider,
           'MSC' AS degree_level,
           'Full Fellowship' AS funding_type,
           'Full tuition fees, monthly living stipend, and return airfare' AS amount_summary,
           'Open to citizens of Chevening-eligible countries including Bangladesh with an undergraduate degree, at least 2 years of work experience, and leadership potential.' AS eligibility_summary,
           '2027-11-04' AS application_deadline,
           'https://www.chevening.org/scholarships/' AS official_source_url
    UNION ALL
    SELECT NULL,
           'Commonwealth Master''s Scholarships',
           'Commonwealth Scholarship Commission (CSC)',
           'MSC',
           'Full Scholarship',
           'Full tuition fees, living allowance, and travel grant',
           'For candidates from low and middle income Commonwealth countries (including Bangladesh) who could not otherwise afford to study a 1-year taught Master''s in the UK.',
           '2027-10-15',
           'https://cscuk.fcdo.gov.uk/scholarships/commonwealth-masters-scholarships/'
    UNION ALL
    SELECT 'University of Manchester',
           'Manchester Humanities & Science International Excellence Award',
           'University of Manchester',
           'MSC',
           'Merit Tuition Reduction',
           '£5,000 - £10,000 tuition fee reduction',
           'Awarded competitively to self-funded international postgraduate applicants holding an offer for eligible taught Master''s programmes.',
           '2027-05-31',
           'https://www.manchester.ac.uk/study/international/finance-and-scholarships/'
    UNION ALL
    SELECT 'University of Leeds',
           'Leeds International Undergraduate Merit Scholarship',
           'University of Leeds',
           'BSC',
           'Merit Tuition Award',
           '£3,000 - £5,000 per year tuition reduction',
           'Available to high-achieving international fee-paying students entering full-time undergraduate BSc programmes.',
           '2027-04-30',
           'https://www.leeds.ac.uk/undergraduate-funding/doc/international-scholarships'
    UNION ALL
    SELECT 'University of Glasgow',
           'Glasgow International Leadership Scholarship',
           'University of Glasgow',
           'BOTH',
           'Tuition Fee Discount',
           '£10,000 tuition fee discount (postgraduate) / £5,000 per year (undergraduate)',
           'Open to international offer-holders from eligible countries including Bangladesh demonstrating strong academic excellence.',
           '2027-06-15',
           'https://www.gla.ac.uk/scholarships/'
) v
WHERE NOT EXISTS (
    SELECT 1 FROM scholarships s WHERE s.title = v.title
);

-- Sample Accommodation Guides
INSERT INTO accommodation_guides (
    title, city_or_region, accommodation_type, summary, guidance_content,
    estimated_weekly_cost_gbp, official_source_url, status, last_verified_at
)
SELECT
    v.title, v.city_or_region, v.accommodation_type, v.summary, v.guidance_content,
    v.estimated_weekly_cost_gbp, v.official_source_url, 'ACTIVE', CURRENT_TIMESTAMP
FROM (
    SELECT 'UKCISA Student Accommodation & Tenancy Checklist' AS title,
           'UK-wide' AS city_or_region,
           'GENERAL_GUIDE' AS accommodation_type,
           'Independent guidance on choosing university halls vs private renting, tenancy deposit protection, and avoiding housing scams.' AS summary,
           CONCAT(
               '1. Apply for university-managed halls as soon as you accept a firm offer — many UK universities guarantee first-year halls if you apply before the summer deadline.\n',
               '2. Never transfer a holding deposit without reading the tenancy agreement and verifying landlord/agent accreditation.\n',
               '3. In England and Wales, assured shorthold tenancy deposits must be protected in a government-approved Tenancy Deposit Scheme (TDS, DPS, or MyDeposits).\n',
               '4. Full-time students are normally exempt from UK Council Tax; request a Student Status Certificate from your university registry.'
           ) AS guidance_content,
           '£130 - £260 / week (varies by city)' AS estimated_weekly_cost_gbp,
           'https://www.ukcisa.org.uk/Information--Advice/Studying--living-in-the-UK/Accommodation' AS official_source_url
    UNION ALL
    SELECT 'University of Manchester Campus Halls Guide',
           'Manchester',
           'UNIVERSITY_HALLS',
           'Catered and self-catered university-managed halls across Fallowfield, Victoria Park, and City Campus.',
           CONCAT(
               'University of Manchester manages halls across three main areas: City Campus (walking distance to engineering/CS buildings), Victoria Park (quiet residential area), and Fallowfield (lively student hub with frequent bus links).\n',
               'Utilities (heating, electricity, water, and campus Wi-Fi) are included in hall fees, making monthly budgeting straightforward for newly arrived Bangladeshi students.'
           ),
           '£145 - £225 / week',
           'https://www.accommodation.manchester.ac.uk/'
    UNION ALL
    SELECT 'London Purpose-Built Student Accommodation (PBSA) Guide',
           'London',
           'PRIVATE_PBSA',
           'Overview of private student studios and en-suite clusters in Zones 1-3 near London universities.',
           CONCAT(
               'Private PBSA providers in London offer en-suite cluster flats and self-contained studios with 24/7 reception, contents insurance, and all bills included.\n',
               'International students without a UK-based guarantor may be asked to pay rent in termly instalments or use an approved guarantor service. Always check proximity to Tube/DLR stations (Zones 2-3 often provide better value than Zone 1).'
           ),
           '£230 - £360 / week',
           'https://www.qmul.ac.uk/residences/'
    UNION ALL
    SELECT 'Leeds & Glasgow Shared Student Housing Overview',
           'Leeds',
           'SHARED_HOUSING',
           'Practical tips for second-year or postgraduate students considering shared flats and private rentals in regional UK cities.',
           CONCAT(
               'Regional UK cities such as Leeds and Glasgow offer significantly lower rent than London. Student unions (LUU / University of Glasgow SRC) often run accredited landlord lists such as Unipol.\n',
               'Confirm whether energy, water, and broadband are included in rent, check the Energy Performance Certificate (EPC), and inspect heating systems before signing a fixed-term contract.'
           ),
           '£120 - £185 / week',
           'https://accommodation.leeds.ac.uk/'
) v
WHERE NOT EXISTS (
    SELECT 1 FROM accommodation_guides g WHERE g.title = v.title
);
