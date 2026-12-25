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

data class CampusLocation(
    val id: String,
    val name: String,
    val shortLabel: String,
    val category: String,
    val isCibt: Boolean = false,
    val mapX: Float,
    val mapY: Float,
    val latitude: Double,
    val longitude: Double,
    val walkMinutesFromGate: Int,
    val distanceLabel: String,
    val openHours: String,
    val roomsAndServices: String,
    val directionsSummary: String,
    val stepsFromGate: List<String>,
    val hardToFind: Boolean = false,
    val floorLevel: String = "",
    val landmarkHint: String = "",
    val photoUrl: String = ""
)

data class CibtTransitOption(
    val id: String,
    val mode: String,
    val durationLabel: String,
    val costLabel: String,
    val routeSummary: String,
    val steps: List<String>
)

enum class LiveClassStatus {
    LIVE_NOW,
    UPCOMING,
    ENDED
}

data class LiveClassScheduleItem(
    val id: String,
    val courseCode: String,
    val courseTitle: String,
    val timeLabel: String,
    val lecturer: String,
    val level: String,
    val roomName: String,
    val status: LiveClassStatus,
    val statusLabel: String,
    val participantsCount: Int,
    val startHour: Int = 8,
    val startMinute: Int = 0,
    val dayOfWeek: String = ""
)

object AtuCatalog {
    val weekDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri")
    val campusMapCategories = listOf("Block", "Canteen", "Auditorium", "Bank", "Clinic", "CIBT", "Other")

    val atuPrograms = listOf(
        "BTech Applied Informatics (INF)",
        "BTech Computer Science (COMS)",
        "BTech Electrical & Electronic Eng. (ETE)",
        "HND Computer Science (CS)",
        "BTech Civil Engineering (CIV)",
        "BTech Marketing (MKT)",
        "BTech Accountancy (ACC)",
        "BTech Mechanical Engineering (ME)",
        "BTech Fashion Design & Textiles (FDT)"
    )

    val atuLevels = listOf(
        "Level 100",
        "Level 200",
        "Level 300",
        "Level 400"
    )

    fun programShortCode(program: String): String {
        val paren = Regex("""\(([A-Z]+)\)""").find(program)?.groupValues?.getOrNull(1)
        if (!paren.isNullOrBlank()) return paren
        return when {
            program.contains("Computer Science", ignoreCase = true) -> "COMS"
            program.contains("Electrical", ignoreCase = true) -> "ETE"
            program.contains("Civil", ignoreCase = true) -> "CIV"
            program.contains("Marketing", ignoreCase = true) -> "MKT"
            program.contains("Account", ignoreCase = true) -> "ACC"
            program.contains("Mechanical", ignoreCase = true) -> "ME"
            program.contains("Fashion", ignoreCase = true) -> "FDT"
            else -> "INF"
        }
    }

    fun levelNumPrefix(level: String): Int {
        return when {
            level.contains("200") -> 2
            level.contains("300") -> 3
            level.contains("400") -> 4
            else -> 1
        }
    }

    fun personalizedTimetableFor(
        program: String,
        level: String,
        nowMillis: Long = System.currentTimeMillis()
    ): List<TimetableClassEntity> {
        val dept = programShortCode(program)
        val lvl = levelNumPrefix(level)
        val isEngineering = dept in setOf("ETE", "CIV", "ME")
        val isBusiness = dept in setOf("MKT", "ACC")
        val isFashion = dept == "FDT"

        val c1 = "$dept ${lvl}01"
        val c2 = if (isBusiness) "MKT ${lvl}02" else if (isFashion) "FDT ${lvl}02" else "COMS ${lvl}02"
        val c3 = if (isBusiness) "ACC ${lvl}03" else if (isFashion) "ART ${lvl}03" else "MATH ${lvl}03"
        val c4 = "$dept ${lvl}04"
        val c5 = "$dept ${lvl}06"
        val c6 = "BTECH ${lvl}08"

        val title1 = when (dept) {
            "ETE" -> "Circuit Theory & Electronics"
            "CIV" -> "Building Technology & Materials"
            "ME" -> "Engineering Mechanics"
            "MKT" -> "Principles of Marketing"
            "ACC" -> "Financial Accounting"
            "FDT" -> "Pattern Drafting & Construction"
            "COMS", "CS" -> "Programming & Algorithms"
            else -> "Applied Informatics & Computing"
        }
        val title2 = when {
            isBusiness -> "Consumer Behaviour & Strategy"
            isFashion -> "Textile Science & Weaving"
            else -> "Structured Programming & Comms"
        }
        val title3 = when {
            isBusiness -> "Business Quantitative Methods"
            isFashion -> "Creative Studio Illustration"
            else -> "Applied Mathematics & Logic"
        }
        val title4 = when (dept) {
            "ETE" -> "Digital Logic & Microcontrollers"
            "CIV" -> "Engineering Surveying & CAD"
            "ME" -> "Thermodynamics & Fluid Systems"
            "MKT" -> "Digital Brand Management"
            "ACC" -> "Cost & Management Accounting"
            "FDT" -> "Garment Technology Lab"
            else -> "Database & Systems Design"
        }
        val title5 = when {
            isEngineering -> "Engineering Workshop Practice"
            isBusiness -> "Enterprise Information Systems"
            isFashion -> "Apparel Production Studio"
            else -> "Networks & Operating Systems"
        }

        val labRoom = when {
            isEngineering -> "Engineering Lab 1"
            isBusiness -> "A-Block 204"
            isFashion -> "Design Studio 2"
            else -> "ICT Lab 2"
        }

        return listOf(
            TimetableClassEntity(
                dayOfWeek = "Mon",
                courseCode = c1,
                courseTitle = title1,
                timeSlot = "08:00 AM - 10:00 AM",
                lecturer = "Dr. Kwaku Boateng",
                room = labRoom,
                createdAt = nowMillis - 10_000
            ),
            TimetableClassEntity(
                dayOfWeek = "Mon",
                courseCode = c2,
                courseTitle = title2,
                timeSlot = "11:00 AM - 01:00 PM",
                lecturer = "Mrs. Abigail Mensah",
                room = "A-Block 104",
                createdAt = nowMillis - 9_000
            ),
            TimetableClassEntity(
                dayOfWeek = "Tue",
                courseCode = c3,
                courseTitle = title3,
                timeSlot = "08:30 AM - 10:30 AM",
                lecturer = "Mr. Samuel Osei",
                room = "Lecture Theatre B",
                createdAt = nowMillis - 8_000
            ),
            TimetableClassEntity(
                dayOfWeek = "Tue",
                courseCode = c4,
                courseTitle = "$title4 (Lab)",
                timeSlot = "01:30 PM - 03:30 PM",
                lecturer = "Dr. Esi Appiah",
                room = labRoom,
                createdAt = nowMillis - 7_000
            ),
            TimetableClassEntity(
                dayOfWeek = "Wed",
                courseCode = c5,
                courseTitle = title5,
                timeSlot = "09:00 AM - 11:00 AM",
                lecturer = "Mr. Isaac Tetteh",
                room = if (lvl >= 3) "CIBT Adabraka" else "B-Block 202",
                createdAt = nowMillis - 6_000
            ),
            TimetableClassEntity(
                dayOfWeek = "Wed",
                courseCode = "LIB ${lvl}00",
                courseTitle = "Research & Information Literacy",
                timeSlot = "02:00 PM - 03:30 PM",
                lecturer = "Ms. Akosua Darko",
                room = "E-Library Hall",
                createdAt = nowMillis - 5_000
            ),
            TimetableClassEntity(
                dayOfWeek = "Thu",
                courseCode = c4,
                courseTitle = title4,
                timeSlot = "08:00 AM - 10:00 AM",
                lecturer = "Dr. Esi Appiah",
                room = "A-Block 201",
                createdAt = nowMillis - 4_000
            ),
            TimetableClassEntity(
                dayOfWeek = "Thu",
                courseCode = c3,
                courseTitle = "$title3 Tutorial",
                timeSlot = "11:30 AM - 01:00 PM",
                lecturer = "Mr. Samuel Osei",
                room = "Room C-12",
                createdAt = nowMillis - 3_000
            ),
            TimetableClassEntity(
                dayOfWeek = "Fri",
                courseCode = c6,
                courseTitle = "Entrepreneurship & Innovation",
                timeSlot = "09:00 AM - 11:00 AM",
                lecturer = "Dr. Nana Yaw Frimpong",
                room = "Main Auditorium",
                createdAt = nowMillis - 2_000
            ),
            TimetableClassEntity(
                dayOfWeek = "Fri",
                courseCode = c1,
                courseTitle = "$dept Seminar (${level})",
                timeSlot = "01:00 PM - 02:30 PM",
                lecturer = "Dr. Kwaku Boateng",
                room = labRoom,
                createdAt = nowMillis - 1_000
            ),
            TimetableClassEntity(
                dayOfWeek = "Wed",
                courseCode = c4,
                courseTitle = "$dept ${level} Semester Project",
                timeSlot = "11:59 PM",
                lecturer = "Project Deadline",
                room = "ATU ONE Submission",
                entryType = TimetableClassEntity.ENTRY_DEADLINE,
                eventDateLabel = "In 6 days",
                eventTimestampMillis = nowMillis + 6L * 86_400_000L,
                reminderEnabled = true,
                reminderLeadMinutes = 15,
                createdAt = nowMillis - 500
            ),
            TimetableClassEntity(
                dayOfWeek = "Fri",
                courseCode = c1,
                courseTitle = "$title1 Exam",
                timeSlot = "09:00 AM - 11:30 AM",
                lecturer = "Final Examination",
                room = "Main Auditorium",
                entryType = TimetableClassEntity.ENTRY_EXAM,
                eventDateLabel = "In 14 days",
                eventTimestampMillis = nowMillis + 14L * 86_400_000L,
                reminderEnabled = true,
                reminderLeadMinutes = 15,
                createdAt = nowMillis - 250
            )
        )
    }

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
        PortalShortcut("main", "ATU Website", "Official University News", "https://atu.edu.gh")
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
            summary = "Student software showcases, hackathon prizes & Accra internship booths.",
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

    val campusLocations = listOf(
        CampusLocation(
            id = "loc_btech_block",
            name = "B-Tech Block",
            shortLabel = "B-Tech",
            category = "Block",
            mapX = 0.44f,
            mapY = 0.38f,
            latitude = 5.5541,
            longitude = -0.2059,
            walkMinutesFromGate = 3,
            distanceLabel = "190m from Tudu Gate",
            openHours = "Mon–Sat • 7:00 AM – 9:30 PM",
            roomsAndServices = "Library and Labs inside",
            directionsSummary = "Library and Labs inside — head north along the central walkway from Tudu Main Gate.",
            stepsFromGate = listOf(
                "Enter ATU Tudu Main Gate from Barnes Road.",
                "Walk north past Central Admin courtyard.",
                "Enter B-Tech Block — Library and Labs inside."
            )
        ),
        CampusLocation(
            id = "loc_k_block",
            name = "K-Block",
            shortLabel = "K-Block",
            category = "Block",
            mapX = 0.28f,
            mapY = 0.44f,
            latitude = 5.5537,
            longitude = -0.2067,
            walkMinutesFromGate = 3,
            distanceLabel = "175m from Tudu Gate",
            openHours = "Mon–Fri • 7:00 AM – 8:30 PM",
            roomsAndServices = "K-Block Lecture Rooms • Department Offices",
            directionsSummary = "Walk past the Main Gate security post and turn left toward the western block corridor.",
            stepsFromGate = listOf(
                "Pass through ATU Tudu Main Gate on Barnes Road.",
                "Bear left along the walkway toward K-Block."
            ),
            hardToFind = true,
            floorLevel = "Ground – 3rd Floor",
            landmarkHint = "West side walkway across from the central courtyard"
        ),
        CampusLocation(
            id = "loc_n_block",
            name = "N-Block",
            shortLabel = "N-Block",
            category = "Block",
            mapX = 0.64f,
            mapY = 0.32f,
            latitude = 5.5545,
            longitude = -0.2052,
            walkMinutesFromGate = 4,
            distanceLabel = "250m from Tudu Gate",
            openHours = "Mon–Fri • 7:00 AM – 8:30 PM",
            roomsAndServices = "N-Block Lecture Halls • Faculty Classrooms",
            directionsSummary = "Continue straight past Central Admin toward the northern classroom wing.",
            stepsFromGate = listOf(
                "Walk north from ATU Tudu Main Gate.",
                "Pass Central Admin on your right and continue to N-Block."
            ),
            hardToFind = true,
            floorLevel = "Ground – 4th Floor",
            landmarkHint = "Northern wing just past the Central Quad"
        ),
        CampusLocation(
            id = "loc_canteen",
            name = "Canteen",
            shortLabel = "Canteen",
            category = "Canteen",
            mapX = 0.36f,
            mapY = 0.70f,
            latitude = 5.5531,
            longitude = -0.2061,
            walkMinutesFromGate = 2,
            distanceLabel = "120m from Tudu Gate",
            openHours = "Mon–Sat • 7:00 AM – 7:00 PM",
            roomsAndServices = "Student Dining • Local & Continental Meals • Drinks & Snacks",
            directionsSummary = "Walk in through Tudu Main Gate and head slightly left toward the student dining area.",
            stepsFromGate = listOf(
                "Enter ATU Tudu Main Gate on Barnes Road.",
                "Walk past the main notice board and turn left to the Canteen."
            )
        ),
        CampusLocation(
            id = "loc_new_auditorium",
            name = "New Auditorium",
            shortLabel = "New Aud.",
            category = "Auditorium",
            mapX = 0.80f,
            mapY = 0.28f,
            latitude = 5.5543,
            longitude = -0.2047,
            walkMinutesFromGate = 4,
            distanceLabel = "270m from Tudu Gate",
            openHours = "Mon–Sat • 7:30 AM – 9:00 PM",
            roomsAndServices = "New Auditorium • Major Lectures • Matriculation & Events",
            directionsSummary = "Follow the eastern campus road past Central Admin up to the New Auditorium plaza.",
            stepsFromGate = listOf(
                "Enter ATU Tudu Main Gate and bear right.",
                "Walk past Central Admin toward the New Auditorium."
            )
        ),
        CampusLocation(
            id = "loc_old_auditorium",
            name = "Old Auditorium",
            shortLabel = "Old Aud.",
            category = "Auditorium",
            mapX = 0.72f,
            mapY = 0.44f,
            latitude = 5.5536,
            longitude = -0.2050,
            walkMinutesFromGate = 3,
            distanceLabel = "195m from Tudu Gate",
            openHours = "Mon–Sat • 7:30 AM – 8:30 PM",
            roomsAndServices = "Old Auditorium • Seminars • Exams & Student Meetings",
            directionsSummary = "Head right past Central Administration along the paved courtyard.",
            stepsFromGate = listOf(
                "Enter ATU Tudu Main Gate and head right past the lawns.",
                "Old Auditorium sits on the east courtyard beside the admin block."
            )
        ),
        CampusLocation(
            id = "loc_banks",
            name = "Banks",
            shortLabel = "Banks",
            category = "Bank",
            mapX = 0.68f,
            mapY = 0.78f,
            latitude = 5.5528,
            longitude = -0.2053,
            walkMinutesFromGate = 2,
            distanceLabel = "110m from Tudu Gate",
            openHours = "Mon–Fri • 8:30 AM – 4:00 PM • ATMs 24/7",
            roomsAndServices = "Campus Banking Branches • Fee Deposits • ATMs",
            directionsSummary = "Take the immediate right walkway after entering Tudu Main Gate.",
            stepsFromGate = listOf(
                "Pass Tudu Main Gate security checkpoint.",
                "Turn right along the frontage lane — campus Banks & ATMs are ahead."
            )
        ),
        CampusLocation(
            id = "loc_clinic",
            name = "Clinic",
            shortLabel = "Clinic",
            category = "Clinic",
            mapX = 0.22f,
            mapY = 0.76f,
            latitude = 5.5529,
            longitude = -0.2069,
            walkMinutesFromGate = 2,
            distanceLabel = "135m from Tudu Gate",
            openHours = "Mon–Sun • Emergency & Student Health Support",
            roomsAndServices = "Student Health Clinic • First Aid • Consultation & Pharmacy",
            directionsSummary = "Walk left from Tudu Main Gate past the notice board toward the campus Clinic.",
            stepsFromGate = listOf(
                "Enter ATU Tudu Main Gate from Barnes Road.",
                "Take the left paved lane toward the western corner to reach the Clinic."
            )
        ),
        CampusLocation(
            id = "loc_library",
            name = "ATU Main Library & E-Center",
            shortLabel = "Library",
            category = "Library",
            mapX = 0.42f,
            mapY = 0.46f,
            latitude = 5.5538,
            longitude = -0.2060,
            walkMinutesFromGate = 2,
            distanceLabel = "150m from Tudu Gate",
            openHours = "Mon–Sat • 7:30 AM – 10:00 PM",
            roomsAndServices = "Main Reading Hall • E-Library Hub • Past Question Reference Desk • Quiet Study Pods",
            directionsSummary = "Enter through Tudu Main Gate, walk straight past Central Admin courtyard, and turn slightly left before the Computing Labs.",
            stepsFromGate = listOf(
                "Enter ATU Tudu Main Gate from Barnes Road.",
                "Walk north ~90m past the security pavilion and main quad.",
                "Turn left at the Administration crosswalk — the 2-storey Main Library & E-Center is directly ahead."
            )
        ),
        CampusLocation(
            id = "loc_ict_labs",
            name = "Applied Informatics & ICT Labs",
            shortLabel = "ICT Labs",
            category = "Lecture Halls",
            mapX = 0.24f,
            mapY = 0.26f,
            latitude = 5.5542,
            longitude = -0.2064,
            walkMinutesFromGate = 3,
            distanceLabel = "230m from Tudu Gate",
            openHours = "Mon–Fri • 7:00 AM – 8:00 PM",
            roomsAndServices = "ICT Lab 1 • ICT Lab 2 • ICT Lab 3 • Computing Lab 1 • Informatics Dept Office",
            directionsSummary = "Follow the main walkway past the Library toward the northwest wing of campus.",
            stepsFromGate = listOf(
                "Walk straight past Tudu Main Gate along the central walkway.",
                "Pass A-Block on your left and continue past the Library courtyard.",
                "Enter the Applied Informatics block for ICT Labs 1–3 and Computing Lab 1."
            )
        ),
        CampusLocation(
            id = "loc_a_block",
            name = "A-Block Lecture Halls",
            shortLabel = "A-Block",
            category = "Lecture Halls",
            mapX = 0.20f,
            mapY = 0.62f,
            latitude = 5.5532,
            longitude = -0.2065,
            walkMinutesFromGate = 2,
            distanceLabel = "110m from Tudu Gate",
            openHours = "Mon–Fri • 7:00 AM – 8:30 PM",
            roomsAndServices = "A-Block 104 • A-Block 201 • Lecture Rooms 101–210 • General Studies",
            directionsSummary = "Immediately to the left as you walk past the Tudu Gate security checkpoint.",
            stepsFromGate = listOf(
                "Pass through ATU Tudu Main Gate on Barnes Road.",
                "Take the first paved path on your left after the student walkway.",
                "A-Block 104 is on the ground floor; A-Block 201 is one flight up."
            )
        ),
        CampusLocation(
            id = "loc_b_block",
            name = "B-Block & Lecture Theatre B",
            shortLabel = "B-Block / LT-B",
            category = "Lecture Halls",
            mapX = 0.58f,
            mapY = 0.24f,
            latitude = 5.5544,
            longitude = -0.2055,
            walkMinutesFromGate = 4,
            distanceLabel = "260m from Tudu Gate",
            openHours = "Mon–Fri • 7:00 AM – 8:30 PM",
            roomsAndServices = "Lecture Theatre B • Room C-12 • Engineering & Applied Maths Wing",
            directionsSummary = "Head straight past Central Admin and the Library toward the northern engineering quadrangle.",
            stepsFromGate = listOf(
                "Start at Tudu Main Gate and walk north along the central concourse.",
                "Keep Central Admin on your right and the Main Library on your left.",
                "Continue straight into the B-Block / C-Block wing for Lecture Theatre B and Room C-12."
            )
        ),
        CampusLocation(
            id = "loc_auditorium",
            name = "ATU Main Auditorium (Great Hall)",
            shortLabel = "Auditorium",
            category = "Lecture Halls",
            mapX = 0.78f,
            mapY = 0.34f,
            latitude = 5.5540,
            longitude = -0.2049,
            walkMinutesFromGate = 3,
            distanceLabel = "210m from Tudu Gate",
            openHours = "Mon–Sat • 7:30 AM – 9:00 PM",
            roomsAndServices = "Main Auditorium • Examination Hall • Tech Expo & Matriculation Venue",
            directionsSummary = "Walk past Central Administration toward the eastern campus plaza.",
            stepsFromGate = listOf(
                "Enter from Barnes Road Tudu Gate and bear right toward Central Admin.",
                "Pass the Administration building on your left.",
                "Follow the paved plaza up to the ATU Main Auditorium."
            )
        ),
        CampusLocation(
            id = "loc_admin",
            name = "Central Administration & Registry",
            shortLabel = "Central Admin",
            category = "Admin",
            mapX = 0.63f,
            mapY = 0.56f,
            latitude = 5.5533,
            longitude = -0.2054,
            walkMinutesFromGate = 2,
            distanceLabel = "130m from Tudu Gate",
            openHours = "Mon–Fri • 8:00 AM – 5:00 PM",
            roomsAndServices = "Academic Affairs • Admissions & Registry • Student Records • Transcripts Desk",
            directionsSummary = "Located prominently to the right of the main entrance quadrangle.",
            stepsFromGate = listOf(
                "Enter ATU Tudu Main Gate and follow the main avenue ~100m.",
                "Look right across the central lawns for the Administration complex.",
                "Ground & 1st floors house Registry, Academic Affairs, and Student Records."
            )
        ),
        CampusLocation(
            id = "loc_finance",
            name = "Finance Office & SIP Support Desk",
            shortLabel = "Finance / SIP",
            category = "Admin",
            mapX = 0.75f,
            mapY = 0.72f,
            latitude = 5.5529,
            longitude = -0.2052,
            walkMinutesFromGate = 2,
            distanceLabel = "100m from Tudu Gate",
            openHours = "Mon–Fri • 8:00 AM – 4:30 PM",
            roomsAndServices = "Tuition Fee Clearance • Student ID Cards • icampus.atu.edu.gh SIP Helpdesk",
            directionsSummary = "Right next to the eastern gate lane, south of Central Administration.",
            stepsFromGate = listOf(
                "From Tudu Main Gate, take the immediate right walkway along the courtyard.",
                "Continue ~80m past the campus notice boards.",
                "Enter the Finance & SIP Support Office for fee receipts and portal clearance."
            )
        ),
        CampusLocation(
            id = "loc_main_gate",
            name = "ATU Tudu Main Gate (Barnes Rd)",
            shortLabel = "Main Gate",
            category = "Campus",
            mapX = 0.48f,
            mapY = 0.87f,
            latitude = 5.5526,
            longitude = -0.2063,
            walkMinutesFromGate = 0,
            distanceLabel = "Campus Entrance • Barnes Rd",
            openHours = "Open 24/7 • Student ID Check",
            roomsAndServices = "Main Security Post • Shuttle & Trotro Drop-off • ATU Hall Annex Crosswalk",
            directionsSummary = "Primary entrance on Barnes Road, Tudu — departure point for ATU buildings and CIBT Campus.",
            stepsFromGate = listOf(
                "Main access gate facing Barnes Road in Tudu, Accra.",
                "Crosswalk leads directly to ATU Hall Annex and Tudu trotro stop."
            )
        ),
        CampusLocation(
            id = "loc_cibt",
            name = "CIBT Campus (Adabraka)",
            shortLabel = "CIBT Campus",
            category = "CIBT",
            isCibt = true,
            mapX = 0.50f,
            mapY = 0.12f,
            latitude = 5.5608,
            longitude = -0.2064,
            walkMinutesFromGate = 14,
            distanceLabel = "1.1 km north of ATU Tudu",
            openHours = "Mon–Sat • 7:30 AM – 8:30 PM",
            roomsAndServices = "CIBT Overflow Lecture Halls • Seminar Rooms • Business & IT Wings",
            directionsSummary = "1.1 km north of ATU Main Campus via Barnes Rd → Castle Rd (Adabraka, near Holy Spirit Cathedral).",
            stepsFromGate = listOf(
                "Exit ATU Tudu Main Gate onto Barnes Road and head north toward Liberia Road.",
                "Walk or ride past the Liberia Road / National Theatre roundabout onto Castle Road.",
                "Continue straight into Adabraka toward Holy Spirit Cathedral.",
                "CIBT Campus sits right off Castle Road beside the Cathedral precinct."
            )
        )
    )

    val cibtTransitOptions = listOf(
        CibtTransitOption(
            id = "cibt_walk",
            mode = "Walk",
            durationLabel = "14 mins",
            costLabel = "Free",
            routeSummary = "1.1 km • Barnes Rd → Liberia Rd → Castle Rd (Adabraka)",
            steps = listOf(
                "Leave ATU Tudu Main Gate and turn north onto Barnes Road.",
                "Cross Liberia Road at the traffic junction toward the Ridge / Adabraka corridor.",
                "Follow Castle Road past Holy Spirit Cathedral junction.",
                "Turn into the CIBT Campus entrance on your left (~14 mins total)."
            )
        ),
        CibtTransitOption(
            id = "cibt_trotro",
            mode = "Trotro / Shuttle",
            durationLabel = "5 mins",
            costLabel = "~GHS 5",
            routeSummary = "Barnes Rd Stop → Adabraka / Cathedral Junction",
            steps = listOf(
                "Wait at the Tudu Main Gate / Barnes Road roadside stop.",
                "Board any trotro heading toward Adabraka, Circle, or Accra Technical Ridge route.",
                "Ask the mate to drop you at 'Holy Spirit Cathedral / Adabraka Junction'.",
                "Walk 2 minutes from Cathedral Junction into CIBT Campus."
            )
        ),
        CibtTransitOption(
            id = "cibt_ride",
            mode = "Bolt / Uber",
            durationLabel = "4 mins",
            costLabel = "GHS 18–25",
            routeSummary = "Direct door-to-door from ATU Tudu Gate to CIBT Adabraka",
            steps = listOf(
                "Set pickup point to 'ATU Tudu Main Gate, Barnes Road'.",
                "Set destination to 'Catholic Institute of Business and Technology (CIBT), Adabraka'.",
                "Fastest option during afternoon rain or tight 10-minute lecture gaps."
            )
        )
    )

    fun findCampusLocationForRoom(roomOrQuery: String): CampusLocation? {
        val q = roomOrQuery.trim()
        if (q.isBlank()) return null
        return when {
            q.contains("cibt", ignoreCase = true) -> campusLocations.find { it.id == "loc_cibt" }
            q.contains("library", ignoreCase = true) -> campusLocations.find { it.id == "loc_library" }
            q.contains("ict", ignoreCase = true) || q.contains("computing", ignoreCase = true) ->
                campusLocations.find { it.id == "loc_ict_labs" }
            q.contains("a-block", ignoreCase = true) -> campusLocations.find { it.id == "loc_a_block" }
            q.contains("theatre", ignoreCase = true) || q.contains("c-12", ignoreCase = true) || q.contains("b-block", ignoreCase = true) ->
                campusLocations.find { it.id == "loc_b_block" }
            q.contains("auditorium", ignoreCase = true) || q.contains("great hall", ignoreCase = true) ->
                campusLocations.find { it.id == "loc_auditorium" }
            q.contains("admin", ignoreCase = true) || q.contains("registry", ignoreCase = true) ->
                campusLocations.find { it.id == "loc_admin" }
            q.contains("finance", ignoreCase = true) || q.contains("sip", ignoreCase = true) ->
                campusLocations.find { it.id == "loc_finance" }
            else -> campusLocations.find {
                it.name.contains(q, ignoreCase = true) ||
                    it.shortLabel.contains(q, ignoreCase = true) ||
                    it.roomsAndServices.contains(q, ignoreCase = true)
            }
        }
    }

    fun generateJitsiRoomName(courseCode: String): String {
        val cleanCode = courseCode
            .uppercase()
            .filter { it.isLetterOrDigit() }
            .ifBlank { "GENERAL" }
            .take(10)
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val suffix = (1..4).map { alphabet.random() }.joinToString("")
        return "ATUONE-$cleanCode-$suffix"
    }

    fun extractJitsiRoomName(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return ""
        val withoutQuery = trimmed.substringBefore("?").substringBefore("#").trimEnd('/')
        val rawRoom = if (withoutQuery.contains("meet.jit.si/", ignoreCase = true)) {
            withoutQuery.substringAfterLast("/")
        } else {
            withoutQuery
        }
        return rawRoom.replace(Regex("[^A-Za-z0-9_-]"), "")
    }

    fun jitsiMeetingUrl(roomName: String): String {
        val clean = extractJitsiRoomName(roomName).ifBlank { "ATUONE-INF101-LIVE" }
        return "https://meet.jit.si/$clean"
    }

    fun buildTodayLiveClasses(
        timetableClasses: List<TimetableClassEntity>,
        currentHourOfDay: Int = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    ): List<LiveClassScheduleItem> {
        val baseSchedule = listOf(
            Triple("INF101", "Introduction to Computing", 8 to "8:00 AM • Dr. Mensah"),
            Triple("COMS102", "Communication Skills", 11 to "11:00 AM • Mrs. Abigail Mensah"),
            Triple("MATH103", "Applied Mathematics I", 14 to "2:00 PM • Mr. Samuel Osei")
        )
        val coreItems = baseSchedule.mapIndexed { index, (code, title, hourMeta) ->
            val startHour = hourMeta.first
            val (status, label) = when (index) {
                0 -> when {
                    currentHourOfDay in 8..10 -> LiveClassStatus.LIVE_NOW to "LIVE NOW - Join"
                    currentHourOfDay < 8 -> LiveClassStatus.UPCOMING to "Starts in 30 mins"
                    else -> LiveClassStatus.LIVE_NOW to "LIVE NOW - Join"
                }
                1 -> when {
                    currentHourOfDay in 11..13 -> LiveClassStatus.LIVE_NOW to "LIVE NOW - Join"
                    currentHourOfDay < 11 -> LiveClassStatus.UPCOMING to "Starts in 30 mins"
                    else -> LiveClassStatus.UPCOMING to "Starts in 30 mins"
                }
                else -> when {
                    currentHourOfDay < 14 -> LiveClassStatus.UPCOMING to "Starts in 30 mins"
                    currentHourOfDay in 14..16 -> LiveClassStatus.LIVE_NOW to "LIVE NOW - Join"
                    else -> LiveClassStatus.ENDED to "Ended"
                }
            }
            LiveClassScheduleItem(
                id = "live_${code.lowercase()}",
                courseCode = code,
                courseTitle = title,
                timeLabel = hourMeta.second,
                lecturer = hourMeta.second.substringAfter("• ").trim(),
                level = "Level 100",
                roomName = "ATUONE-$code-LIVE",
                status = status,
                statusLabel = label,
                participantsCount = if (status == LiveClassStatus.LIVE_NOW) 34 else if (status == LiveClassStatus.UPCOMING) 12 else 0,
                startHour = startHour,
                startMinute = 0,
                dayOfWeek = ""
            )
        }

        val extraClasses = timetableClasses
            .filter { !it.isPlannerEvent }
            .filter { cls ->
                val compact = cls.courseCode.replace(" ", "").uppercase()
                compact !in setOf("INF101", "COMS102", "MATH103")
            }
            .distinctBy { it.courseCode }
            .take(3)
            .map { cls ->
                val compact = cls.courseCode.replace(" ", "").uppercase()
                val (parsedHour, parsedMinute) = parseStartTime(cls.timeSlot)
                LiveClassScheduleItem(
                    id = "live_tt_${cls.id}",
                    courseCode = compact,
                    courseTitle = cls.courseTitle,
                    timeLabel = "${cls.dayOfWeek} • ${cls.timeSlot} • ${cls.lecturer}",
                    lecturer = cls.lecturer,
                    level = "Level 100",
                    roomName = "ATUONE-$compact-2026",
                    status = LiveClassStatus.UPCOMING,
                    statusLabel = "Starts in 30 mins",
                    participantsCount = 15,
                    startHour = parsedHour,
                    startMinute = parsedMinute,
                    dayOfWeek = cls.dayOfWeek
                )
            }

        return coreItems + extraClasses
    }

    fun parseStartTime(timeSlot: String): Pair<Int, Int> {
        val firstPart = timeSlot.substringBefore("-").trim().uppercase()
        val match = Regex("""(\d{1,2})(?::(\d{2}))?\s*(AM|PM)?""").find(firstPart)
            ?: return 9 to 0
        var hour = match.groupValues[1].toIntOrNull() ?: 9
        val minute = (match.groupValues[2].toIntOrNull() ?: 0).coerceIn(0, 59)
        val amPm = match.groupValues[3]
        when (amPm) {
            "PM" -> if (hour in 1..11) hour += 12
            "AM" -> if (hour == 12) hour = 0
        }
        return hour.coerceIn(0, 23) to minute
    }

    fun nextOccurrenceTimestampMillis(
        dayOfWeek: String,
        hourOfDay: Int,
        minute: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val cal = java.util.Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(java.util.Calendar.HOUR_OF_DAY, hourOfDay.coerceIn(0, 23))
            set(java.util.Calendar.MINUTE, minute.coerceIn(0, 59))
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val targetCalendarDay = when (dayOfWeek.trim().lowercase()) {
            "mon", "monday" -> java.util.Calendar.MONDAY
            "tue", "tuesday" -> java.util.Calendar.TUESDAY
            "wed", "wednesday" -> java.util.Calendar.WEDNESDAY
            "thu", "thursday" -> java.util.Calendar.THURSDAY
            "fri", "friday" -> java.util.Calendar.FRIDAY
            else -> null
        }
        if (targetCalendarDay != null) {
            var guard = 0
            while ((cal.get(java.util.Calendar.DAY_OF_WEEK) != targetCalendarDay || cal.timeInMillis <= nowMillis + 60_000L) && guard < 8) {
                cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
                guard++
            }
        } else if (cal.timeInMillis <= nowMillis + 60_000L) {
            cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    val libraryCourseCodes = listOf(
        "INF101", "INF102", "COMS102", "MATH103", "ETE204",
        "ENG101", "ACC101", "MKT201", "CIV101", "HND", "GEN100", "STORY"
    )

    val libraryCategories = listOf("Textbooks", "Storybooks", "Lecture Notes", "Projects")

    fun seededLibraryBooks(): List<LibraryBookEntity> {
        val now = System.currentTimeMillis()
        return listOf(
            LibraryBookEntity(
                id = "book_inf101",
                title = "INF101 Introduction to Computing",
                authorOrUploader = "Dr. Mensah",
                courseCode = "INF101",
                level = "Level 100",
                category = "Textbooks",
                pages = 320,
                downloads = 418,
                rating = 4.9,
                description = "Foundational computing concepts, binary systems, CPU architecture, operating systems, and campus ICT labs for ATU Level 100.",
                coverColorHex = 0xFF0077CC,
                samplePagesText = buildSampleBookPages(
                    title = "INF101 Introduction to Computing",
                    author = "Dr. Mensah",
                    chapters = listOf(
                        "Chapter 1: Foundations of Computing\n\nA computer system combines hardware (CPU, RAM, storage, I/O) with system and application software. In ATU Applied Informatics labs, students master how instructions move through the fetch-decode-execute cycle.",
                        "Chapter 2: Number Systems & Binary Logic\n\nComputers represent all numbers, text, and media in binary (base 2). Practice converting 11010110₂ to decimal (214) and hexadecimal (D6). Boolean gates (AND, OR, NOT, XOR) form the basis of modern processors.",
                        "Chapter 3: Operating Systems & Campus Security\n\nOperating systems manage memory, files, and processes. Always protect your ATU SIP portal (icampus.atu.edu.gh) with strong unique passwords and verify HTTPS before signing in."
                    )
                ),
                createdAt = now - 12_000
            ),
            LibraryBookEntity(
                id = "book_percy",
                title = "Percy Jackson & The Lightening Bolt ⚡️",
                authorOrUploader = "Rick Riordan",
                courseCode = "STORY",
                level = "All Levels",
                category = "Storybooks",
                pages = 999,
                downloads = 612,
                rating = 4.9,
                description = "Campus leisure classic following Percy Jackson across quests, friendship, and mythology — unwind after evening labs.",
                coverColorHex = 0xFF6A3DE8,
                samplePagesText = buildSampleBookPages(
                    title = "Percy Jackson & The Lightening Bolt ⚡️",
                    author = "Rick Riordan",
                    chapters = listOf(
                        "Prologue: Look, I Didn't Want to Be a Half-Blood\n\nIf you're reading this because you think you might be one, my advice is: close this book right now. Being a half-blood is dangerous, scary, and gets you chased on field trips.",
                        "Chapter 1: I Accidentally Vaporize My Pre-Algebra Teacher\n\nUntil sixth grade, strange things seemed to follow Percy everywhere. A museum tour changes everything when Greek myths step off the marble pedestals and into real life.",
                        "Chapter 2: Three Old Ladies Knit the Socks of Death\n\nOn the ride back from Yancy Academy, Percy realizes Camp Half-Blood awaits—and a stolen lightning bolt must be recovered before the summer solstice."
                    )
                ),
                createdAt = now - 11_000
            ),
            LibraryBookEntity(
                id = "book_coms102",
                title = "COMS102 Programming in C Notes",
                authorOrUploader = "Dr. Esi Appiah",
                courseCode = "COMS102",
                level = "Level 100",
                category = "Lecture Notes",
                pages = 145,
                downloads = 354,
                rating = 4.8,
                description = "Complete Level 100 lecture notes covering C syntax, pointers, arrays, structs, and lab exercises for ATU Computing students.",
                coverColorHex = 0xFF0A7E64,
                samplePagesText = buildSampleBookPages(
                    title = "COMS102 Programming in C Notes",
                    author = "Dr. Esi Appiah",
                    chapters = listOf(
                        "Unit 1: Anatomy of a C Program\n\nEvery C program begins execution inside int main(void). Always include <stdio.h> for printf/scanf, compile with gcc -Wall, and initialize variables before reading them.",
                        "Unit 2: Loops, Functions & Modularity\n\nUse for-loops for counted iteration and while-loops for sentinel-controlled input. Break large ATU lab tasks into small, testable functions.",
                        "Unit 3: Pointers & Arrays\n\nAn array name decays to a pointer to its first element. Passing pointers to functions allows in-place updates without copying large structs."
                    )
                ),
                createdAt = now - 10_000
            ),
            LibraryBookEntity(
                id = "book_ete204",
                title = "ETE204 Circuit Theory",
                authorOrUploader = "Engr. K. Boateng",
                courseCode = "ETE204",
                level = "Level 200",
                category = "Textbooks",
                pages = 280,
                downloads = 265,
                rating = 4.7,
                description = "Ohm's & Kirchhoff's laws, Nodal and Mesh analysis, Thevenin/Norton equivalents, and AC phasor circuits.",
                coverColorHex = 0xFFD97706,
                samplePagesText = buildSampleBookPages(
                    title = "ETE204 Circuit Theory",
                    author = "Engr. K. Boateng",
                    chapters = listOf(
                        "Chapter 1: KVL & KCL Fundamentals\n\nKirchhoff's Current Law states that the algebraic sum of currents entering a node equals zero. Kirchhoff's Voltage Law states that the sum of voltages around any closed loop equals zero.",
                        "Chapter 2: Thevenin & Norton Theorems\n\nAny linear two-terminal network can be simplified to a single voltage source Vth in series with an equivalent resistance Rth.",
                        "Chapter 3: Sinusoidal Steady-State Analysis\n\nConvert inductors (jωL) and capacitors (1 / jωC) into frequency-domain impedances to solve AC networks algebraically."
                    )
                ),
                createdAt = now - 9_000
            ),
            LibraryBookEntity(
                id = "book_smart_hostel",
                title = "Final Year Project: Smart Hostel Finder",
                authorOrUploader = "Kwame Darko (L400)",
                courseCode = "HND",
                level = "Level 400",
                category = "Projects",
                pages = 96,
                downloads = 290,
                rating = 4.9,
                description = "Capstone HND/BTech project report detailing architecture, Tudu hostel mapping, pricing verification, and Android UI design.",
                coverColorHex = 0xFF0088CC,
                samplePagesText = buildSampleBookPages(
                    title = "Final Year Project: Smart Hostel Finder",
                    author = "Kwame Darko (L400)",
                    chapters = listOf(
                        "Abstract & Problem Statement\n\nFresh ATU students arriving at Tudu struggle to compare semester prices, walking distance, and verified caretaker contacts. Smart Hostel Finder centralizes verified hostels near Barnes Road.",
                        "Chapter 3: System Architecture\n\nBuilt using Kotlin, Jetpack Compose, and Room persistence with direct WhatsApp and dialer intents for instant caretaker outreach.",
                        "Chapter 5: Conclusions & Recommendations\n\nPilot testing with 60 ATU Level 100 students reduced hostel search time from 4 days to under 30 minutes."
                    )
                ),
                createdAt = now - 8_000
            ),
            LibraryBookEntity(
                id = "book_handbook",
                title = "ATU Student Handbook 2025/26",
                authorOrUploader = "ATU Academic Registry",
                courseCode = "GEN100",
                level = "All Levels",
                category = "Lecture Notes",
                pages = 84,
                downloads = 530,
                rating = 4.9,
                description = "Official academic regulations, 4.0 GPA classification table, examination rules, SRC guidelines, and student support contacts.",
                coverColorHex = 0xFF1E3A8A,
                samplePagesText = buildSampleBookPages(
                    title = "ATU Student Handbook 2025/26",
                    author = "ATU Academic Registry",
                    chapters = listOf(
                        "Section 1: Academic Grading & Classification\n\nATU uses the 4.0 grading scale: A (4.0), B+ (3.5), B (3.0), C+ (2.5), C (2.0), D+ (1.5), D (1.0), F (0.0). First Class honors begin at 3.60 CGPA.",
                        "Section 2: Examination Conduct & Attendance\n\nStudents must maintain at least 75% lecture attendance and present a valid ATU Student ID card 15 minutes before exam start.",
                        "Section 3: Campus Facilities & Offices\n\nCentral Administration, Finance/SIP Helpdesk (icampus.atu.edu.gh), Main Library, and CIBT overflow lecture halls are indexed in the ATU ONE Campus Map."
                    )
                ),
                createdAt = now - 7_000
            ),
            LibraryBookEntity(
                id = "book_inf102",
                title = "INF102 Data Structures",
                authorOrUploader = "Dr. A. Mensah",
                courseCode = "INF102",
                level = "Level 100",
                category = "Textbooks",
                pages = 360,
                downloads = 389,
                rating = 4.8,
                description = "Stacks, queues, linked lists, trees, sorting algorithms, and Big-O complexity explained with step-by-step diagrams.",
                coverColorHex = 0xFF0284C7,
                samplePagesText = buildSampleBookPages(
                    title = "INF102 Data Structures",
                    author = "Dr. A. Mensah",
                    chapters = listOf(
                        "Chapter 1: Asymptotic Complexity (Big-O)\n\nMeasure algorithm scalability by counting dominant operations: O(1) array lookup, O(log n) binary search, O(n log n) merge sort.",
                        "Chapter 2: Stacks, Queues & Linked Lists\n\nStacks operate LIFO (Last-In, First-Out) while queues operate FIFO (First-In, First-Out), essential for task schedulers and expression evaluation.",
                        "Chapter 3: Trees & Graph Traversal\n\nBinary Search Trees preserve sorted order; Breadth-First Search (BFS) finds shortest unweighted paths across campus route graphs."
                    )
                ),
                createdAt = now - 6_000
            ),
            LibraryBookEntity(
                id = "book_eng101",
                title = "ENG101 Communication Skills Notes",
                authorOrUploader = "Mrs. Abigail Mensah",
                courseCode = "ENG101",
                level = "Level 100",
                category = "Lecture Notes",
                pages = 112,
                downloads = 310,
                rating = 4.6,
                description = "Technical report writing, formal memos, subject-verb concord, and presentation skills for ATU engineering & IT students.",
                coverColorHex = 0xFF0F766E,
                samplePagesText = buildSampleBookPages(
                    title = "ENG101 Communication Skills Notes",
                    author = "Mrs. Abigail Mensah",
                    chapters = listOf(
                        "Module 1: Formal Memos & Business Letters\n\nA formal internal memo includes TO, FROM, DATE, SUBJECT, clear objective opening, structured body paragraphs, and actionable closing.",
                        "Module 2: Concord & Sentence Clarity\n\nEnsure singular subjects take singular verbs even when separated by prepositional phrases such as 'A list of courses is posted on SIP.'",
                        "Module 3: Technical Report Structure\n\nOrganize project reports with Title Page, Abstract, Table of Contents, Introduction, Methodology, Findings, and References."
                    )
                ),
                createdAt = now - 5_000
            ),
            LibraryBookEntity(
                id = "book_acc101",
                title = "ACC101 Accounting Past Questions",
                authorOrUploader = "Dept. of Accountancy",
                courseCode = "ACC101",
                level = "Level 100",
                category = "Lecture Notes",
                pages = 138,
                downloads = 276,
                rating = 4.7,
                description = "Solved financial accounting past exam questions covering double-entry ledgers, trial balances, and income statements.",
                coverColorHex = 0xFF9333EA,
                samplePagesText = buildSampleBookPages(
                    title = "ACC101 Accounting Past Questions",
                    author = "Dept. of Accountancy",
                    chapters = listOf(
                        "2025 Past Paper: Double-Entry & Trial Balance\n\nEvery debit entry has a corresponding credit entry: Assets = Liabilities + Equity. Practice balancing cash books and bank reconciliation statements.",
                        "2024 Past Paper: Statement of Profit or Loss\n\nCompute Gross Profit = Net Sales - Cost of Goods Sold, then deduct operating expenses to determine Net Profit for the fiscal period."
                    )
                ),
                createdAt = now - 4_000
            ),
            LibraryBookEntity(
                id = "book_mkt201",
                title = "MKT201 Marketing Textbook",
                authorOrUploader = "Prof. Nana Ama Osei",
                courseCode = "MKT201",
                level = "Level 200",
                category = "Textbooks",
                pages = 294,
                downloads = 198,
                rating = 4.6,
                description = "Marketing mix (4Ps/7Ps), Ghanaian consumer behavior, digital branding, and SME market research case studies.",
                coverColorHex = 0xFFE11D48,
                samplePagesText = buildSampleBookPages(
                    title = "MKT201 Marketing Textbook",
                    author = "Prof. Nana Ama Osei",
                    chapters = listOf(
                        "Chapter 1: Core Marketing Concepts\n\nMarketing delivers value by understanding customer needs, segmenting target markets, and positioning products clearly.",
                        "Chapter 2: Digital Channels & Ghanaian SMEs\n\nCombine WhatsApp Business catalogs, mobile money convenience, and campus word-of-mouth to scale student-led ventures."
                    )
                ),
                createdAt = now - 3_000
            ),
            LibraryBookEntity(
                id = "book_civ101",
                title = "CIV101 Building Technology Notes",
                authorOrUploader = "Engr. T. Aryee",
                courseCode = "CIV101",
                level = "Level 100",
                category = "Lecture Notes",
                pages = 164,
                downloads = 224,
                rating = 4.7,
                description = "Site preparation, concrete mix ratios, foundation types, masonry bonding, and Ghana building safety standards.",
                coverColorHex = 0xFFB45309,
                samplePagesText = buildSampleBookPages(
                    title = "CIV101 Building Technology Notes",
                    author = "Engr. T. Aryee",
                    chapters = listOf(
                        "Topic 1: Site Investigation & Foundations\n\nStrip, pad, raft, and pile foundations transfer structural loads safely based on soil bearing capacity.",
                        "Topic 2: Concrete Technology & Curing\n\nStandard 1:2:4 mix ratios require proper water-cement balance and 7–28 day moist curing for full compressive strength."
                    )
                ),
                createdAt = now - 2_000
            ),
            LibraryBookEntity(
                id = "book_hnd_guide",
                title = "HND Project Guide 2026",
                authorOrUploader = "ATU Academic Board",
                courseCode = "HND",
                level = "Level 300",
                category = "Projects",
                pages = 72,
                downloads = 445,
                rating = 4.9,
                description = "Official ATU 2026 proposal template, supervisor defense checklist, APA/IEEE referencing, and formatting rules.",
                coverColorHex = 0xFF2563EB,
                samplePagesText = buildSampleBookPages(
                    title = "HND Project Guide 2026",
                    author = "ATU Academic Board",
                    chapters = listOf(
                        "Part 1: Proposal Approval Workflow\n\nSubmit a 3-page synopsis covering Background, Problem Statement, Objectives, Scope, and Methodology before Week 4.",
                        "Part 2: Formatting & Viva Defense Tips\n\nUse 12pt Times New Roman or clean sans-serif, 1.5 line spacing, numbered figures/tables, and prepare a 7-minute live presentation."
                    )
                ),
                createdAt = now - 1_000
            )
        )
    }

    private fun buildSampleBookPages(
        title: String,
        author: String,
        chapters: List<String>
    ): String {
        val cover = "$title\nBy $author\n\nAccra Technical University — ATU ONE E-Library\nVerified Academic & Campus Edition"
        return (listOf(cover) + chapters).joinToString("|||PAGE|||")
    }

    fun seededLeaderboard(): List<UploaderLeaderboardEntity> = listOf(
        UploaderLeaderboardEntity("01241108B", "Kofi Asante", booksUploaded = 5, points = 250),
        UploaderLeaderboardEntity("01252044B", "Akua Adjei", booksUploaded = 4, points = 200),
        UploaderLeaderboardEntity("01253910B", "Daniel Tetteh", booksUploaded = 3, points = 150)
    )
}
