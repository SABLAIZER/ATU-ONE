package com.example.data

data class GradeOption(
    val label: String,
    val points: Double,
    val description: String
)

data class GpaSummary(
    val cgpa: Double,
    val totalCredits: Int,
    val totalGradePoints: Double,
    val classification: String,
    val encouragement: String
)

data class PastQuestionPdf(
    val id: String,
    val fileName: String,
    val semester: String,
    val year: String,
    val pages: Int,
    val sizeLabel: String,
    val sampleQuestions: List<String>
)

data class PastQuestionCourse(
    val id: String,
    val code: String,
    val title: String,
    val department: String,
    val level: String,
    val pdfs: List<PastQuestionPdf>
)

data class HostelListing(
    val id: String,
    val name: String,
    val rating: Double,
    val distanceLabel: String,
    val pricePerSemesterGhs: Int,
    val badge: String,
    val amenities: List<String>,
    val nearTudu: Boolean,
    val availableNow: Boolean,
    val phone: String,
    val whatsappDigits: String,
    val address: String,
    val description: String
)

data class CampusAnnouncement(
    val id: String,
    val title: String,
    val category: String,
    val dateLabel: String,
    val location: String,
    val summary: String,
    val fullDetails: String,
    val isUrgent: Boolean = false
)

data class PortalShortcut(
    val id: String,
    val title: String,
    val subtitle: String,
    val url: String
)

object AtuCatalog {
    val weekDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri")

    val gradeScale = listOf(
        GradeOption("A", 4.0, "80 - 100% (Excellent)"),
        GradeOption("B+", 3.5, "75 - 79% (Very Good)"),
        GradeOption("B", 3.0, "70 - 74% (Good)"),
        GradeOption("C+", 2.5, "65 - 69% (Fairly Good)"),
        GradeOption("C", 2.0, "60 - 64% (Average)"),
        GradeOption("D+", 1.5, "55 - 59% (Below Average)"),
        GradeOption("D", 1.0, "50 - 54% (Marginal Pass)"),
        GradeOption("F", 0.0, "Below 50% (Fail)")
    )

    fun pointsForGrade(grade: String): Double {
        return gradeScale.find { it.label.equals(grade.trim(), ignoreCase = true) }?.points ?: 0.0
    }

    fun calculateGpa(courses: List<CourseEntity>): GpaSummary {
        if (courses.isEmpty()) {
            return GpaSummary(
                cgpa = 0.0,
                totalCredits = 0,
                totalGradePoints = 0.0,
                classification = "No Courses Yet",
                encouragement = "Add your ATU courses below to compute your CGPA."
            )
        }
        val totalCredits = courses.sumOf { it.credits.coerceAtLeast(0) }
        val totalPoints = courses.sumOf { it.credits.coerceAtLeast(0) * pointsForGrade(it.grade) }
        val cgpa = if (totalCredits > 0) totalPoints / totalCredits else 0.0
        val (classification, encouragement) = when {
            cgpa >= 3.60 -> "First Class" to "Outstanding academic excellence!"
            cgpa >= 3.00 -> "Second Class Upper" to "Great performance! Keep it up!"
            cgpa >= 2.50 -> "Second Class Lower" to "Solid progress — push for Upper!"
            cgpa >= 2.00 -> "Third Class" to "Stay focused and aim higher next semester."
            cgpa >= 1.50 -> "Pass" to "Meet your academic advisor for extra support."
            else -> "Academic Probation" to "Use Past Questions & Timetable to bounce back!"
        }
        return GpaSummary(
            cgpa = cgpa,
            totalCredits = totalCredits,
            totalGradePoints = totalPoints,
            classification = classification,
            encouragement = encouragement
        )
    }

    val portalShortcuts = listOf(
        PortalShortcut("sip", "SIP Portal", "Results, Registration & Fees", "https://icampus.atu.edu.gh"),
        PortalShortcut("vclass", "Virtual Class", "Course Materials & Quizzes", "https://vclass.atu.edu.gh"),
        PortalShortcut("main", "ATU Website", "Official University News", "https://atu.edu.gh"),
        PortalShortcut("library", "E-Library", "Journals & Research Hub", "https://library.atu.edu.gh")
    )

    val pastQuestionCourses = listOf(
        PastQuestionCourse(
            id = "course_ict",
            code = "ICT",
            title = "Information & Communication Technology",
            department = "Applied Informatics",
            level = "Level 100",
            pdfs = listOf(
                PastQuestionPdf(
                    id = "pdf_ict_101_2025",
                    fileName = "ICT101_Intro_to_ICT_EndSem_2025.pdf",
                    semester = "Semester 1",
                    year = "2025",
                    pages = 10,
                    sizeLabel = "1.4 MB",
                    sampleQuestions = listOf(
                        "Q1. Distinguish between system software and application software with three ATU campus examples each.",
                        "Q2. Convert the binary number 11010110₂ into hexadecimal and decimal equivalents.",
                        "Q3. Explain how two-factor authentication protects the ATU Student Information Portal."
                    )
                ),
                PastQuestionPdf(
                    id = "pdf_ict_101_mid_2024",
                    fileName = "ICT101_MidSemester_Quiz_2024.pdf",
                    semester = "Semester 1",
                    year = "2024",
                    pages = 5,
                    sizeLabel = "780 KB",
                    sampleQuestions = listOf(
                        "Q1. Describe the fetch-decode-execute cycle in a modern processor.",
                        "Q2. Compare RAM, ROM, and NVMe SSD storage in student workstations."
                    )
                ),
                PastQuestionPdf(
                    id = "pdf_ict_104_2025",
                    fileName = "INF104_Database_Systems_2025.pdf",
                    semester = "Semester 2",
                    year = "2025",
                    pages = 12,
                    sizeLabel = "1.9 MB",
                    sampleQuestions = listOf(
                        "Q1. Normalize the ATU Hostel Allocation table up to 3NF.",
                        "Q2. Write SQL queries to list all Level 100 Applied Informatics students with CGPA >= 3.50."
                    )
                )
            )
        ),
        PastQuestionCourse(
            id = "course_maths",
            code = "Maths",
            title = "Applied Mathematics & Discrete Logic",
            department = "Mathematics & Statistics",
            level = "Level 100",
            pdfs = listOf(
                PastQuestionPdf(
                    id = "pdf_math_103_2025",
                    fileName = "MATH103_Applied_Maths_EndSem_2025.pdf",
                    semester = "Semester 1",
                    year = "2025",
                    pages = 11,
                    sizeLabel = "1.7 MB",
                    sampleQuestions = listOf(
                        "Q1. Solve using Gaussian elimination: 2x + y - z = 8, -3x - y + 2z = -11, -2x + y + 2z = -3.",
                        "Q2. Find dy/dx for y = (3x² + 2) * e^(2x) and locate stationary points.",
                        "Q3. Evaluate ∫₀² (4x³ - 3x + 5) dx."
                    )
                ),
                PastQuestionPdf(
                    id = "pdf_math_106_2024",
                    fileName = "MATH106_Discrete_Structures_2024.pdf",
                    semester = "Semester 2",
                    year = "2024",
                    pages = 9,
                    sizeLabel = "1.3 MB",
                    sampleQuestions = listOf(
                        "Q1. Construct the truth table for (p ∧ ¬q) → (p ∨ r).",
                        "Q2. Use mathematical induction to prove 1 + 2 + ... + n = n(n + 1)/2."
                    )
                )
            )
        ),
        PastQuestionCourse(
            id = "course_coms",
            code = "Communication Skills",
            title = "Academic & Technical Communication",
            department = "General Studies",
            level = "Level 100",
            pdfs = listOf(
                PastQuestionPdf(
                    id = "pdf_coms_102_2025",
                    fileName = "COMS102_Communication_Skills_2025.pdf",
                    semester = "Semester 1",
                    year = "2025",
                    pages = 8,
                    sizeLabel = "1.1 MB",
                    sampleQuestions = listOf(
                        "Q1. Draft a formal memo to the ATU Librarian requesting extended reading hours for exams.",
                        "Q2. Identify and correct five concord and modifier errors in the provided technical passage."
                    )
                ),
                PastQuestionPdf(
                    id = "pdf_coms_102_2024",
                    fileName = "COMS102_Report_Writing_Guide_2024.pdf",
                    semester = "Semester 2",
                    year = "2024",
                    pages = 7,
                    sizeLabel = "940 KB",
                    sampleQuestions = listOf(
                        "Q1. Outline the structure of an engineering feasibility report.",
                        "Q2. Discuss four barriers to effective group communication."
                    )
                )
            )
        ),
        PastQuestionCourse(
            id = "course_programming",
            code = "Programming",
            title = "Structured Programming & Algorithms",
            department = "Applied Informatics",
            level = "Level 100",
            pdfs = listOf(
                PastQuestionPdf(
                    id = "pdf_inf_102_2025",
                    fileName = "INF102_Structured_Programming_2025.pdf",
                    semester = "Semester 1",
                    year = "2025",
                    pages = 13,
                    sizeLabel = "2.0 MB",
                    sampleQuestions = listOf(
                        "Q1. Write a function in Python/Java to compute student GPA from a list of grade-credit pairs.",
                        "Q2. Trace binary search on the sorted array [12, 18, 25, 34, 49, 63, 78] for target 49."
                    )
                ),
                PastQuestionPdf(
                    id = "pdf_inf_108_2024",
                    fileName = "INF108_Web_Technologies_2024.pdf",
                    semester = "Semester 2",
                    year = "2024",
                    pages = 10,
                    sizeLabel = "1.5 MB",
                    sampleQuestions = listOf(
                        "Q1. Build a semantic HTML5 form for ATU hostel reservation.",
                        "Q2. Compare CSS Flexbox and CSS Grid with layout examples."
                    )
                )
            )
        )
    )

    val hostels = listOf(
        HostelListing(
            id = "h_atu_annex",
            name = "ATU Hall Annex",
            rating = 4.8,
            distanceLabel = "120m from ATU Tudu Gate • 2 min walk",
            pricePerSemesterGhs = 2400,
            badge = "Official Annex",
            amenities = listOf("2-in-a-room", "Wi-Fi", "24/7 Security", "Study Hall"),
            nearTudu = true,
            availableNow = true,
            phone = "024 412 0981",
            whatsappDigits = "233244120981",
            address = "Barnes Road, Adjacent ATU Tudu Main Gate",
            description = "Right across from ATU Tudu Gate with backup power, study lounge, and biometric security."
        ),
        HostelListing(
            id = "h_tudu_breeze",
            name = "Tudu Breeze Hostel",
            rating = 4.6,
            distanceLabel = "300m from ATU Tudu • 4 min walk",
            pricePerSemesterGhs = 3200,
            badge = "Top Rated",
            amenities = listOf("Private AC", "En-suite", "Fiber Wi-Fi"),
            nearTudu = true,
            availableNow = true,
            phone = "050 988 4210",
            whatsappDigits = "233509884210",
            address = "Tudu Crescent, behind ATU Engineering Block",
            description = "Quiet air-conditioned rooms ideal for Level 100–400 Informatics and Engineering students."
        ),
        HostelListing(
            id = "h_barnes_residence",
            name = "Barnes Road Student Residence",
            rating = 4.4,
            distanceLabel = "450m from ATU Tudu • 6 min walk",
            pricePerSemesterGhs = 1950,
            badge = "Budget Pick",
            amenities = listOf("4-in-a-room", "Kitchenette", "Water Flow"),
            nearTudu = true,
            availableNow = true,
            phone = "020 744 3190",
            whatsappDigits = "233207443190",
            address = "Barnes Road Link, Tudu - Adabraka",
            description = "Affordable shared student rooms with clean shared kitchens and laundry area."
        ),
        HostelListing(
            id = "h_adabraka_scholars",
            name = "Adabraka Scholars Lodge",
            rating = 4.5,
            distanceLabel = "850m from ATU Tudu • 10 min walk",
            pricePerSemesterGhs = 2850,
            badge = "Available",
            amenities = listOf("2-in-a-room", "Study Desk", "Generator"),
            nearTudu = false,
            availableNow = true,
            phone = "024 891 0332",
            whatsappDigits = "233248910332",
            address = "Kwame Nkrumah Ave, Adabraka",
            description = "Spacious furnished student rooms with easy trotro access to Tudu and Circle."
        )
    )

    val announcements = listOf(
        CampusAnnouncement(
            id = "ann_sip_reg",
            title = "Semester Registration Deadline — Friday",
            category = "Academics",
            dateLabel = "Due Friday • 5:00 PM",
            location = "ATU Student Portal (SIP)",
            summary = "Verify your Applied Informatics courses & fee clearance on SIP before late registration.",
            fullDetails = "All Level 100–400 students must confirm course registration on icampus.atu.edu.gh and check their fee clearance bar in the ATU ONE Student Portal.",
            isUrgent = true
        ),
        CampusAnnouncement(
            id = "ann_tech_expo",
            title = "ATU Tech & Informatics Expo 2026",
            category = "Events",
            dateLabel = "Sat, Nov 28 • 10:00 AM",
            location = "ATU Main Auditorium, Tudu",
            summary = "Student software demos, hackathon prizes & Accra internship booths.",
            fullDetails = "Open to all ATU students! Bring your Student ID for free entry, CV reviews, and networking with Ghanaian tech leads."
        ),
        CampusAnnouncement(
            id = "ann_library_hours",
            title = "24-Hour Library Study Week Starts Monday",
            category = "Campus",
            dateLabel = "Mon, Dec 7 • All Week",
            location = "ATU Main Library & E-Center",
            summary = "Extended reading rooms & past question revision sessions with senior tutors.",
            fullDetails = "Present your valid ATU Student ID at the main desk after 9:00 PM. Download past question PDFs ahead of time in the Questions tab."
        )
    )
}
