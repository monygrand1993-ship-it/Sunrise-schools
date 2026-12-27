package com.sunrise.school

import android.app.Activity
import android.os.Bundle
import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.text.Editable
import android.text.TextWatcher
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Teacher(
    val id: String,
    val name: String,
    val subject: String,
    val grade: String,
    val classroom: String,
    val username: String,
    val password: String
)

data class AttendanceRecord(
    val studentId: String,
    val date: String,
    val status: String
)

data class GradeRecord(
    val studentId: String,
    val subject: String,
    val grade: String,
    val date: String
)

data class HomeworkRecord(
    val grade: String,
    val classroom: String,
    val subject: String,
    val description: String,
    val date: String
)

class MainActivity : Activity() {

    private val prefs by lazy {
        getSharedPreferences("sunrise_data", Context.MODE_PRIVATE)
    }

    private val students = mutableListOf<Student>()
    private val teachers = mutableListOf<Teacher>()
    private val attendance = mutableListOf<AttendanceRecord>()
    private val grades = mutableListOf<GradeRecord>()
    private val homework = mutableListOf<HomeworkRecord>()

    private lateinit var root: LinearLayout

    private var currentTeacher = ""
    private var currentStudentId = ""

    private val today: String
        get() = SimpleDateFormat(
            "yyyy-MM-dd",
            Locale.getDefault()
        ).format(Date())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadData()
        showLogin()
    }

    // ---------------- واجهة التطبيق ----------------

    private fun setupScreen(title: String) {
        root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(20, 16, 20, 24)
        root.setBackgroundColor(Color.rgb(245, 248, 252))

        val heading = TextView(this)
        heading.text = title
        heading.textSize = 24f
        heading.setTextColor(Color.rgb(25, 75, 130))
        heading.gravity = Gravity.CENTER
        heading.setPadding(8, 18, 8, 24)
        root.addView(heading)

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
    }

    private fun message(value: String) {
        val text = TextView(this)
        text.text = value
        text.textSize = 16f
        text.setTextColor(Color.DKGRAY)
        text.setPadding(10, 10, 10, 10)
        root.addView(text)
    }

    private fun field(
        hint: String,
        value: String = ""
    ): EditText {
        val edit = EditText(this)
        edit.hint = hint
        edit.setText(value)
        edit.textSize = 16f
        root.addView(edit)
        return edit
    }

    private fun button(
        title: String,
        action: () -> Unit
    ) {
        val b = Button(this)
        b.text = title
        b.textSize = 15f

        root.addView(
            b,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        b.setOnClickListener { action() }
    }

    private fun notifyUser(text: String) {
        Toast.makeText(
            this,
            text,
            Toast.LENGTH_LONG
        ).show()
    }

    private fun backButton(action: () -> Unit) {
        button("رجوع") { action() }
    }

    private fun confirmDelete(
        title: String,
        action: () -> Unit
    ) {
        android.app.AlertDialog.Builder(this)
            .setTitle("تأكيد الحذف")
            .setMessage(title)
            .setNegativeButton("إلغاء", null)
            .setPositiveButton("حذف") { _, _ -> action() }
            .show()
    }

    private fun uniqueUsername(
        username: String,
        exceptStudentId: String = "",
        exceptTeacherId: String = ""
    ): Boolean {
        val user = username.trim()

        if (user.isBlank() || user == "admin") return false

        val studentUsed = students.any {
            it.id != exceptStudentId &&
            (it.parentUsername == user ||
             it.studentUsername == user)
        }

        val teacherUsed = teachers.any {
            it.id != exceptTeacherId &&
            it.username == user
        }

        return !studentUsed && !teacherUsed
    }

    // ---------------- تسجيل الدخول ----------------

    private fun showLogin() {
        setupScreen("مدارس صن رايز")
        message("مرحباً بك في نظام إدارة المدارس")

        val username = field("اسم المستخدم")
        val password = field("كلمة المرور")
        password.inputType = 129

        button("تسجيل الدخول") {
            val user = username.text.toString().trim()
            val pass = password.text.toString()

            val admin = TestAccounts.login(user, pass)

            if (admin != null) {
                adminDashboard()
                return@button
            }

            val teacher = teachers.find {
                it.username == user && it.password == pass
            }

            if (teacher != null) {
                currentTeacher = teacher.id
                teacherDashboard()
                return@button
            }

            val parent = students.find {
                it.parentUsername == user &&
                it.parentPassword == pass
            }

            if (parent != null) {
                parentDashboard(user)
                return@button
            }

            val student = students.find {
                it.studentUsername == user &&
                it.studentPassword == pass
            }

            if (student != null) {
                currentStudentId = student.id
                studentDashboard()
                return@button
            }

            notifyUser("اسم المستخدم أو كلمة المرور غير صحيحة")
        }

        message("حساب الإدارة التجريبي")
        message("اسم المستخدم: admin")
        message("كلمة المرور: 123456")
    }

    // ---------------- الإدارة ----------------

    private fun adminDashboard() {
        setupScreen("لوحة الإدارة")

        message("مرحباً بك في إدارة مدارس صن رايز")

        button("إضافة طالب") { studentForm() }
        button("إدارة الطلاب والبحث") { studentManagement() }
        button("إضافة معلم") { teacherForm() }
        button("إدارة المعلمين") { teacherManagement() }
        button("تقارير المدرسة") { schoolReports() }
        button("عرض الواجبات") { showAllHomework() }
        button("تسجيل الخروج") { showLogin() }
    }

    // ---------------- إضافة وتعديل الطلاب ----------------

    private fun studentForm(studentId: String = "") {
        val old = students.find { it.id == studentId }

        setupScreen(
            if (old == null) "إضافة طالب جديد" else "تعديل بيانات الطالب"
        )

        val number = field("الرقم الدراسي", old?.studentNumber ?: "")
        val name = field("اسم الطالب", old?.name ?: "")
        val grade = field("الصف الدراسي", old?.grade ?: "")
        val classroom = field("الفصل", old?.classroom ?: "")
        val subjects = field("المواد مفصولة بفاصلة", old?.subjects ?: "")
        val parentName = field("اسم ولي الأمر", old?.parentName ?: "")
        val parentPhone = field("هاتف ولي الأمر", old?.parentPhone ?: "")

        message("بيانات حساب ولي الأمر")
        val parentUsername = field("اسم مستخدم ولي الأمر", old?.parentUsername ?: "")
        val parentPassword = field("كلمة مرور ولي الأمر", old?.parentPassword ?: "")

        message("بيانات حساب الطالب")
        val studentUsername = field("اسم مستخدم الطالب", old?.studentUsername ?: "")
        val studentPassword = field("كلمة مرور الطالب", old?.studentPassword ?: "")

        button("حفظ بيانات الطالب") {
            val required = listOf(
                number.text.toString(),
                name.text.toString(),
                grade.text.toString(),
                parentUsername.text.toString(),
                parentPassword.text.toString(),
                studentUsername.text.toString(),
                studentPassword.text.toString()
            )

            if (required.any { it.isBlank() }) {
                notifyUser("أكمل البيانات الأساسية والحسابات")
                return@button
            }

            val pUser = parentUsername.text.toString().trim()
            val sUser = studentUsername.text.toString().trim()

            if (pUser == sUser) {
                notifyUser("يجب أن يختلف حساب ولي الأمر عن حساب الطالب")
                return@button
            }

            if (
                !uniqueUsername(pUser, studentId) ||
                !uniqueUsername(sUser, studentId)
            ) {
                notifyUser("اسم المستخدم مستخدم مسبقاً أو غير صالح")
                return@button
            }

            val duplicateNumber = students.any {
                it.id != studentId &&
                it.studentNumber == number.text.toString().trim()
            }

            if (duplicateNumber) {
                notifyUser("الرقم الدراسي مسجل لطالب آخر")
                return@button
            }

            val newStudent = Student(
                id = old?.id ?: System.currentTimeMillis().toString(),
                studentNumber = number.text.toString().trim(),
                name = name.text.toString().trim(),
                grade = grade.text.toString().trim(),
                classroom = classroom.text.toString().trim(),
                subjects = subjects.text.toString().trim(),
                parentName = parentName.text.toString().trim(),
                parentPhone = parentPhone.text.toString().trim(),
                parentUsername = pUser,
                parentPassword = parentPassword.text.toString(),
                studentUsername = sUser,
                studentPassword = studentPassword.text.toString()
            )

            if (old == null) {
                students.add(newStudent)
            } else {
                val index = students.indexOfFirst { it.id == studentId }
                if (index >= 0) students[index] = newStudent
            }

            saveData()
            notifyUser("تم حفظ بيانات الطالب وحساباته")
            adminDashboard()
        }

        backButton { adminDashboard() }
    }

    private fun studentManagement() {
        setupScreen("إدارة الطلاب")

        val search = field("ابحث بالاسم أو الرقم الدراسي")
        val results = LinearLayout(this)
        results.orientation = LinearLayout.VERTICAL
        root.addView(results)

        fun refresh(query: String) {
            results.removeAllViews()

            val filtered = students.filter {
                it.name.contains(query, true) ||
                it.studentNumber.contains(query, true)
            }

            if (filtered.isEmpty()) {
                val empty = TextView(this)
                empty.text = "لا توجد نتائج"
                empty.textSize = 16f
                results.addView(empty)
            }

            filtered.forEach { student ->
                val card = LinearLayout(this)
                card.orientation = LinearLayout.VERTICAL
                card.setPadding(8, 12, 8, 12)

                val info = TextView(this)
                info.text =
                    "${student.name}\nالرقم: ${student.studentNumber}\n" +
                    "الصف: ${student.grade} - ${student.classroom}"
                info.textSize = 16f
                card.addView(info)

                val edit = Button(this)
                edit.text = "تعديل بيانات الطالب"
                card.addView(edit)
                edit.setOnClickListener {
                    studentForm(student.id)
                }

                val delete = Button(this)
                delete.text = "حذف الطالب"
                card.addView(delete)
                delete.setOnClickListener {
                    confirmDelete("هل تريد حذف ${student.name}؟") {
                        students.removeAll { it.id == student.id }
                        attendance.removeAll { it.studentId == student.id }
                        grades.removeAll { it.studentId == student.id }
                        saveData()
                        studentManagement()
                    }
                }

                results.addView(card)
            }
        }

        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(
                s: CharSequence?, start: Int, count: Int, after: Int
            ) {}

            override fun onTextChanged(
                s: CharSequence?, start: Int, before: Int, count: Int
            ) {
                refresh(s?.toString() ?: "")
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        refresh("")

        backButton { adminDashboard() }
    }

    // ---------------- إضافة وتعديل المعلمين ----------------

    private fun teacherForm(teacherId: String = "") {
        val old = teachers.find { it.id == teacherId }

        setupScreen(
            if (old == null) "إضافة معلم" else "تعديل بيانات المعلم"
        )

        val name = field("اسم المعلم", old?.name ?: "")
        val subject = field("المادة", old?.subject ?: "")
        val grade = field("الصف الذي يدرسه", old?.grade ?: "")
        val classroom = field("الفصل", old?.classroom ?: "")
        val username = field("اسم المستخدم", old?.username ?: "")
        val password = field("كلمة المرور", old?.password ?: "")

        button("حفظ المعلم") {
            val user = username.text.toString().trim()

            if (
                name.text.isBlank() ||
                subject.text.isBlank() ||
                grade.text.isBlank() ||
                user.isBlank() ||
                password.text.isBlank()
            ) {
                notifyUser("أكمل جميع البيانات")
                return@button
            }

            if (!uniqueUsername(user, exceptTeacherId = teacherId)) {
                notifyUser("اسم المستخدم مستخدم مسبقاً أو غير صالح")
                return@button
            }

            val newTeacher = Teacher(
                id = old?.id ?: System.currentTimeMillis().toString(),
                name = name.text.toString().trim(),
                subject = subject.text.toString().trim(),
                grade = grade.text.toString().trim(),
                classroom = classroom.text.toString().trim(),
                username = user,
                password = password.text.toString()
            )

            if (old == null) {
                teachers.add(newTeacher)
            } else {
                val index = teachers.indexOfFirst { it.id == teacherId }
                if (index >= 0) teachers[index] = newTeacher
            }

            saveData()
            notifyUser("تم حفظ بيانات المعلم")
            adminDashboard()
        }

        backButton { adminDashboard() }
    }

    private fun teacherManagement() {
        setupScreen("إدارة المعلمين")

        if (teachers.isEmpty()) message("لا يوجد معلمون")

        teachers.forEach { teacher ->
            message(
                "الاسم: ${teacher.name}\nالمادة: ${teacher.subject}\n" +
                "الصف: ${teacher.grade}\nالفصل: ${teacher.classroom}\n" +
                "المستخدم: ${teacher.username}"
            )

            button("تعديل ${teacher.name}") {
                teacherForm(teacher.id)
            }

            button("حذف ${teacher.name}") {
                confirmDelete("هل تريد حذف المعلم ${teacher.name}؟") {
                    teachers.removeAll { it.id == teacher.id }
                    saveData()
                    teacherManagement()
                }
            }
        }

        backButton { adminDashboard() }
    }

    // ---------------- تقارير الإدارة ----------------

    private fun schoolReports() {
        setupScreen("تقارير المدرسة")

        message("إجمالي الطلاب: ${students.size}")
        message("إجمالي المعلمين: ${teachers.size}")
        message("سجلات الحضور: ${attendance.size}")
        message("الدرجات المسجلة: ${grades.size}")
        message("الواجبات المنشورة: ${homework.size}")

        message("ملخص حضور اليوم: $today")

        val todayRecords = attendance.filter { it.date == today }
        message("الحاضرون: ${todayRecords.count { it.status == "حاضر" }}")
        message("الغائبون: ${todayRecords.count { it.status == "غائب" }}")

        message("تفاصيل الطلاب")

        students.forEach { student ->
            val records = attendance.filter {
                it.studentId == student.id
            }

            val present = records.count { it.status == "حاضر" }
            val absent = records.count { it.status == "غائب" }

            message(
                "${student.name} - ${student.grade}\n" +
                "أيام الحضور المسجلة: $present\n" +
                "أيام الغياب المسجلة: $absent"
            )
        }

        backButton { adminDashboard() }
    }

    // ---------------- لوحة المعلم ----------------

    private fun teacherDashboard() {
        val teacher = teachers.find { it.id == currentTeacher }

        if (teacher == null) {
            showLogin()
            return
        }

        setupScreen("لوحة المعلم")
        message("مرحباً أستاذ ${teacher.name}")
        message("المادة: ${teacher.subject}")
        message("الصف: ${teacher.grade} - ${teacher.classroom}")

        button("عرض طلاب فصلي") {
            teacherStudents(teacher)
        }

        button("تسجيل الحضور والغياب") {
            attendanceScreen(teacher)
        }

        button("إدخال درجات الطلاب") {
            gradesScreen(teacher)
        }

        button("إضافة واجب للفصل") {
            homeworkScreen(teacher)
        }

        button("عرض واجبات الفصل") {
            showTeacherHomework(teacher)
        }

        button("تقرير الفصل") {
            teacherReport(teacher)
        }

        button("تسجيل الخروج") {
            currentTeacher = ""
            showLogin()
        }
    }

    private fun assignedStudents(teacher: Teacher): List<Student> {
        return students.filter {
            it.grade.equals(teacher.grade, true) &&
            it.classroom.equals(teacher.classroom, true)
        }
    }

    private fun teacherStudents(teacher: Teacher) {
        setupScreen("طلاب الفصل")

        val list = assignedStudents(teacher)

        if (list.isEmpty()) message("لا يوجد طلاب في هذا الصف والفصل")

        list.forEach {
            message(
                "${it.name}\nالرقم الدراسي: ${it.studentNumber}\n" +
                "المواد: ${it.subjects}"
            )
        }

        backButton { teacherDashboard() }
    }

    // ---------------- الحضور ----------------

    private fun attendanceScreen(teacher: Teacher) {
        setupScreen("تسجيل الحضور والغياب")
        message("التاريخ: $today")

        val list = assignedStudents(teacher)

        if (list.isEmpty()) message("لا يوجد طلاب في فصل المعلم")

        list.forEach { student ->
            message("${student.name} - ${student.studentNumber}")

            val choices = RadioGroup(this)
            choices.orientation = RadioGroup.HORIZONTAL

            val present = RadioButton(this)
            present.text = "حاضر"
            present.id = 1

            val absent = RadioButton(this)
            absent.text = "غائب"
            absent.id = 2

            choices.addView(present)
            choices.addView(absent)
            root.addView(choices)

            val old = attendance.find {
                it.studentId == student.id && it.date == today
            }

            if (old?.status == "حاضر") present.isChecked = true
            if (old?.status == "غائب") absent.isChecked = true

            button("حفظ ${student.name}") {
                val status = when (choices.checkedRadioButtonId) {
                    1 -> "حاضر"
                    2 -> "غائب"
                    else -> ""
                }

                if (status.isBlank()) {
                    notifyUser("اختر حالة الحضور أولاً")
                    return@button
                }

                attendance.removeAll {
                    it.studentId == student.id && it.date == today
                }

                attendance.add(
                    AttendanceRecord(student.id, today, status)
                )

                saveData()
                notifyUser("تم حفظ حالة ${student.name}")
            }
        }

        backButton { teacherDashboard() }
    }

    // ---------------- الدرجات ----------------

    private fun gradesScreen(teacher: Teacher) {
        setupScreen("إدخال الدرجات")

        val list = assignedStudents(teacher)

        if (list.isEmpty()) message("لا يوجد طلاب في الفصل")

        list.forEach { student ->
            message("${student.name} - ${student.studentNumber}")

            val subject = field("المادة", teacher.subject)
            val mark = field("الدرجة")

            button("حفظ درجة ${student.name}") {
                val subjectName = subject.text.toString().trim()
                val value = mark.text.toString().trim()

                if (subjectName.isBlank() || value.isBlank()) {
                    notifyUser("أدخل المادة والدرجة")
                    return@button
                }

                val numeric = value.toDoubleOrNull()
                if (numeric == null || numeric < 0 || numeric > 100) {
                    notifyUser("أدخل درجة رقمية من 0 إلى 100")
                    return@button
                }

                grades.add(
                    GradeRecord(
                        student.id,
                        subjectName,
                        value,
                        today
                    )
                )

                saveData()
                notifyUser("تم حفظ الدرجة")
            }
        }

        backButton { teacherDashboard() }
    }

    // ---------------- الواجبات ----------------

    private fun homeworkScreen(teacher: Teacher) {
        setupScreen("إضافة واجب")

        message("الصف: ${teacher.grade}")
        message("الفصل: ${teacher.classroom}")

        val subject = field("المادة", teacher.subject)
        val description = field("تفاصيل الواجب")

        button("نشر الواجب") {
            if (
                subject.text.isBlank() ||
                description.text.isBlank()
            ) {
                notifyUser("أدخل المادة وتفاصيل الواجب")
                return@button
            }

            homework.add(
                HomeworkRecord(
                    teacher.grade,
                    teacher.classroom,
                    subject.text.toString().trim(),
                    description.text.toString().trim(),
                    today
                )
            )

            saveData()
            notifyUser("تم نشر الواجب للفصل")
            teacherDashboard()
        }

        backButton { teacherDashboard() }
    }

    private fun showTeacherHomework(teacher: Teacher) {
        setupScreen("واجبات الفصل")

        val list = homework.filter {
            it.grade == teacher.grade &&
            it.classroom == teacher.classroom
        }

        if (list.isEmpty()) message("لا توجد واجبات")

        list.forEach {
            message(
                "المادة: ${it.subject}\n" +
                "الواجب: ${it.description}\n" +
                "التاريخ: ${it.date}"
            )
        }

        backButton { teacherDashboard() }
    }

    private fun teacherReport(teacher: Teacher) {
        setupScreen("تقرير الفصل")

        val list = assignedStudents(teacher)
        message("عدد الطلاب: ${list.size}")

        list.forEach { student ->
            val records = attendance.filter {
                it.studentId == student.id
            }

            val present = records.count { it.status == "حاضر" }
            val absent = records.count { it.status == "غائب" }

            message(
                "${student.name}\nالحضور: $present\nالغياب: $absent"
            )

            grades.filter { it.studentId == student.id }.forEach {
                message("المادة: ${it.subject} - الدرجة: ${it.grade}")
            }
        }

        backButton { teacherDashboard() }
    }

    // ---------------- ولي الأمر ----------------

    private fun parentDashboard(username: String) {
        setupScreen("حساب ولي الأمر")
        message("مرحباً بك في حساب ولي الأمر")

        val children = students.filter {
            it.parentUsername == username
        }

        if (children.isEmpty()) {
            message("لا يوجد طالب مرتبط بهذا الحساب")
        }

        children.forEach {
            showStudentInformation(it)
        }

        button("تسجيل الخروج") { showLogin() }
    }

    // ---------------- الطالب ----------------

    private fun studentDashboard() {
        setupScreen("حساب الطالب")

        val student = students.find {
            it.id == currentStudentId
        }

        if (student == null) {
            message("لم يتم العثور على بيانات الطالب")
        } else {
            showStudentInformation(student)
        }

        button("تسجيل الخروج") {
            currentStudentId = ""
            showLogin()
        }
    }

    // ---------------- بيانات الطالب ----------------

    private fun showStudentInformation(student: Student) {
        message(
            "بيانات الطالب\n" +
            "الاسم: ${student.name}\n" +
            "الرقم الدراسي: ${student.studentNumber}\n" +
            "الصف: ${student.grade}\n" +
            "الفصل: ${student.classroom}\n" +
            "المواد: ${student.subjects}\n" +
            "ولي الأمر: ${student.parentName}"
        )

        message("سجل الحضور والغياب")

        val records = attendance.filter {
            it.studentId == student.id
        }.sortedByDescending { it.date }

        if (records.isEmpty()) {
            message("لا توجد سجلات حضور")
        } else {
            records.forEach {
                message("${it.date}: ${it.status}")
            }
        }

        message("الدرجات")

        val studentGrades = grades.filter {
            it.studentId == student.id
        }.sortedByDescending { it.date }

        if (studentGrades.isEmpty()) {
            message("لا توجد درجات مسجلة")
        } else {
            studentGrades.forEach {
                message(
                    "المادة: ${it.subject}\n" +
                    "الدرجة: ${it.grade}\n" +
                    "التاريخ: ${it.date}"
                )
            }
        }

        message("الواجبات")

        val studentHomework = homework.filter {
            it.grade == student.grade &&
            (it.classroom.isBlank() || it.classroom == student.classroom)
        }

        if (studentHomework.isEmpty()) {
            message("لا توجد واجبات لهذا الفصل")
        } else {
            studentHomework.forEach {
                message(
                    "المادة: ${it.subject}\n" +
                    "الواجب: ${it.description}\n" +
                    "التاريخ: ${it.date}"
                )
            }
        }
    }

    private fun showAllHomework() {
        setupScreen("جميع الواجبات")

        if (homework.isEmpty()) message("لا توجد واجبات")

        homework.forEach {
            message(
                "الصف: ${it.grade}\nالفصل: ${it.classroom}\n" +
                "المادة: ${it.subject}\nالواجب: ${it.description}\n" +
                "التاريخ: ${it.date}"
            )
        }

        backButton { adminDashboard() }
    }

    // ---------------- حفظ البيانات ----------------

    private fun saveData() {
        val studentArray = JSONArray()

        students.forEach {
            val obj = JSONObject()
            obj.put("id", it.id)
            obj.put("number", it.studentNumber)
            obj.put("name", it.name)
            obj.put("grade", it.grade)
            obj.put("classroom", it.classroom)
            obj.put("subjects", it.subjects)
            obj.put("parentName", it.parentName)
            obj.put("parentPhone", it.parentPhone)
            obj.put("parentUsername", it.parentUsername)
            obj.put("parentPassword", it.parentPassword)
            obj.put("studentUsername", it.studentUsername)
            obj.put("studentPassword", it.studentPassword)
            studentArray.put(obj)
        }

        val teacherArray = JSONArray()

        teachers.forEach {
            val obj = JSONObject()
            obj.put("id", it.id)
            obj.put("name", it.name)
            obj.put("subject", it.subject)
            obj.put("grade", it.grade)
            obj.put("classroom", it.classroom)
            obj.put("username", it.username)
            obj.put("password", it.password)
            teacherArray.put(obj)
        }

        val attendanceArray = JSONArray()

        attendance.forEach {
            val obj = JSONObject()
            obj.put("studentId", it.studentId)
            obj.put("date", it.date)
            obj.put("status", it.status)
            attendanceArray.put(obj)
        }

        val gradeArray = JSONArray()

        grades.forEach {
            val obj = JSONObject()
            obj.put("studentId", it.studentId)
            obj.put("subject", it.subject)
            obj.put("grade", it.grade)
            obj.put("date", it.date)
            gradeArray.put(obj)
        }

        val homeworkArray = JSONArray()

        homework.forEach {
            val obj = JSONObject()
            obj.put("grade", it.grade)
            obj.put("classroom", it.classroom)
            obj.put("subject", it.subject)
            obj.put("description", it.description)
            obj.put("date", it.date)
            homeworkArray.put(obj)
        }

        prefs.edit()
            .putString("students", studentArray.toString())
            .putString("teachers", teacherArray.toString())
            .putString("attendance", attendanceArray.toString())
            .putString("grades", gradeArray.toString())
            .putString("homework", homeworkArray.toString())
            .apply()
    }

    // ---------------- استعادة البيانات ----------------

    private fun loadData() {
        try {
            val studentArray = JSONArray(
                prefs.getString("students", "[]")
            )

            for (i in 0 until studentArray.length()) {
                val obj = studentArray.getJSONObject(i)

                students.add(
                    Student(
                        id = obj.optString("id"),
                        studentNumber = obj.optString("number"),
                        name = obj.optString("name"),
                        grade = obj.optString("grade"),
                        classroom = obj.optString("classroom"),
                        subjects = obj.optString("subjects"),
                        parentName = obj.optString("parentName"),
                        parentPhone = obj.optString("parentPhone"),
                        parentUsername = obj.optString("parentUsername"),
                        parentPassword = obj.optString("parentPassword"),
                        studentUsername = obj.optString("studentUsername"),
                        studentPassword = obj.optString("studentPassword")
                    )
                )
            }

            val teacherArray = JSONArray(
                prefs.getString("teachers", "[]")
            )

            for (i in 0 until teacherArray.length()) {
                val obj = teacherArray.getJSONObject(i)

                teachers.add(
                    Teacher(
                        id = obj.optString("id"),
                        name = obj.optString("name"),
                        subject = obj.optString("subject"),
                        grade = obj.optString("grade"),
                        classroom = obj.optString("classroom"),
                        username = obj.optString("username"),
                        password = obj.optString("password")
                    )
                )
            }

            val attendanceArray = JSONArray(
                prefs.getString("attendance", "[]")
            )

            for (i in 0 until attendanceArray.length()) {
                val obj = attendanceArray.getJSONObject(i)

                attendance.add(
                    AttendanceRecord(
                        obj.optString("studentId"),
                        obj.optString("date"),
                        obj.optString("status")
                    )
                )
            }

            val gradeArray = JSONArray(
                prefs.getString("grades", "[]")
            )

            for (i in 0 until gradeArray.length()) {
                val obj = gradeArray.getJSONObject(i)

                grades.add(
                    GradeRecord(
                        obj.optString("studentId"),
                        obj.optString("subject"),
                        obj.optString("grade"),
                        obj.optString("date")
                    )
                )
            }

            val homeworkArray = JSONArray(
                prefs.getString("homework", "[]")
            )

            for (i in 0 until homeworkArray.length()) {
                val obj = homeworkArray.getJSONObject(i)

                homework.add(
                    HomeworkRecord(
                        obj.optString("grade"),
                        obj.optString("classroom"),
                        obj.optString("subject"),
                        obj.optString("description"),
                        obj.optString("date")
                    )
                )
            }

        } catch (e: Exception) {
            students.clear()
            teachers.clear()
            attendance.clear()
            grades.clear()
            homework.clear()
        }
    }
}
