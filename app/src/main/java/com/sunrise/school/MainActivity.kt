package com.sunrise.school

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private val students = mutableListOf<Student>()
    private val attendance = mutableMapOf<String, String>()

    private lateinit var root: LinearLayout
    private var currentUser: UserAccount? = null

    private val blue = 0xFF1565C0.toInt()
    private val darkBlue = 0xFF0D47A1.toInt()
    private val white = 0xFFFFFFFF.toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showLogin()
    }

    private fun setupScreen() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            setBackgroundColor(0xFFF5F7FA.toInt())
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
    }

    private fun addTitle(text: String) {
        root.addView(TextView(this).apply {
            this.text = text
            textSize = 25f
            setTextColor(darkBlue)
            gravity = Gravity.CENTER
            setPadding(8, 24, 8, 24)
        })
    }

    private fun addText(text: String) {
        root.addView(TextView(this).apply {
            this.text = text
            textSize = 17f
            setTextColor(0xFF222222.toInt())
            setPadding(8, 12, 8, 12)
        })
    }

    private fun addButton(text: String, action: () -> Unit) {
        val button = Button(this).apply {
            this.text = text
            textSize = 16f
            setTextColor(white)
            setBackgroundColor(blue)
            setOnClickListener { action() }
        }

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 8, 0, 8)
        root.addView(button, params)
    }

    private fun createField(label: String, value: String = ""): EditText {
        val field = EditText(this).apply {
            hint = label
            textSize = 16f
            setText(value)
        }
        root.addView(field)
        return field
    }

    private fun showLogin() {
        setupScreen()
        addTitle("مدارس صن رايز")
        addText("مرحباً بك في نظام إدارة المدارس")
        addText("أدخل بيانات حسابك التجريبي")

        val username = createField("اسم المستخدم")

        val password = createField("كلمة المرور").apply {
            inputType = 129
        }

        addButton("تسجيل الدخول") {
            val account = TestAccounts.login(
                username.text.toString(),
                password.text.toString()
            )

            if (account == null) {
                Toast.makeText(
                    this,
                    "بيانات الدخول غير صحيحة",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                currentUser = account
                openDashboard(account)
            }
        }
    }

    private fun openDashboard(user: UserAccount) {
        when (user.role) {
            UserRole.ADMIN -> showAdminDashboard()
            UserRole.TEACHER -> showTeacherDashboard()
            UserRole.PARENT -> showParentDashboard()
            UserRole.STUDENT -> showStudentDashboard()
        }
    }

    private fun showAdminDashboard() {
        setupScreen()
        addTitle("لوحة الإدارة")
        addText("مرحباً بك في حساب الإدارة")

        addButton("إدارة الطلاب") {
            showStudents()
        }

        addButton("إضافة طالب جديد") {
            showStudentForm()
        }

        addButton("إدارة المعلمين") {
            showTeachers()
        }

        addButton("تسجيل الخروج") {
            logout()
        }
    }

    private fun showStudents() {
        setupScreen()
        addTitle("إدارة الطلاب")

        addButton("إضافة طالب") {
            showStudentForm()
        }

        val search = createField("ابحث باسم الطالب أو رقمه")

        val results = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        root.addView(results)

        fun refresh(query: String = "") {
            results.removeAllViews()

            val filtered = students.filter {
                it.name.contains(query, true) ||
                it.studentNumber.contains(query, true)
            }

            if (filtered.isEmpty()) {
                results.addView(TextView(this).apply {
                    text = "لا توجد بيانات طلاب حالياً"
                    textSize = 16f
                    setPadding(8, 20, 8, 20)
                })
            }

            filtered.forEach { student ->
                results.addView(TextView(this).apply {
                    text = """
                        اسم الطالب: ${student.name}
                        الرقم: ${student.studentNumber}
                        الصف: ${student.grade}
                        ولي الأمر: ${student.parentName}
                        الهاتف: ${student.parentPhone}
                    """.trimIndent()
                    textSize = 16f
                    setTextColor(0xFF222222.toInt())
                    setPadding(12, 18, 12, 18)
                    setBackgroundColor(white)
                })

                val edit = Button(this).apply {
                    text = "تعديل بيانات الطالب"
                    setOnClickListener {
                        showStudentForm(student)
                    }
                }
                results.addView(edit)

                val delete = Button(this).apply {
                    text = "حذف الطالب"
                    setOnClickListener {
                        AlertDialog.Builder(this@MainActivity)
                            .setMessage("هل تريد حذف ${student.name}؟")
                            .setPositiveButton("حذف") { _, _ ->
                                students.remove(student)
                                refresh(search.text.toString())
                            }
                            .setNegativeButton("إلغاء", null)
                            .show()
                    }
                }
                results.addView(delete)
            }
        }

        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(
                s: CharSequence?, start: Int, count: Int, after: Int
            ) {}

            override fun onTextChanged(
                s: CharSequence?, start: Int, before: Int, count: Int
            ) {
                refresh(s.toString())
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        refresh()

        addButton("العودة للإدارة") {
            showAdminDashboard()
        }
    }

    private fun showStudentForm(student: Student? = null) {
        setupScreen()
        addTitle(if (student == null) "إضافة طالب" else "تعديل طالب")

        val number = createField(
            "رقم الطالب",
            student?.studentNumber ?: ""
        )
        val name = createField(
            "اسم الطالب",
            student?.name ?: ""
        )
        val grade = createField(
            "الصف الدراسي",
            student?.grade ?: ""
        )
        val parent = createField(
            "اسم ولي الأمر",
            student?.parentName ?: ""
        )
        val phone = createField(
            "هاتف ولي الأمر",
            student?.parentPhone ?: ""
        )

        addButton("حفظ البيانات") {
            val studentNumber = number.text.toString().trim()
            val studentName = name.text.toString().trim()

            if (studentNumber.isEmpty() || studentName.isEmpty()) {
                Toast.makeText(
                    this,
                    "أدخل رقم الطالب واسمه",
                    Toast.LENGTH_SHORT
                ).show()
                return@addButton
            }

            val updated = Student(
                id = student?.id ?: System.currentTimeMillis().toString(),
                studentNumber = studentNumber,
                name = studentName,
                grade = grade.text.toString().trim(),
                parentName = parent.text.toString().trim(),
                parentPhone = phone.text.toString().trim()
            )

            if (student == null) {
                students.add(updated)
            } else {
                val index = students.indexOf(student)
                if (index >= 0) students[index] = updated
            }

            Toast.makeText(this, "تم الحفظ", Toast.LENGTH_SHORT).show()
            showStudents()
        }

        addButton("رجوع") {
            showStudents()
        }
    }

    private fun showTeachers() {
        setupScreen()
        addTitle("إدارة المعلمين")
        addText("هذه شاشة تجريبية لإدارة المعلمين.")
        addText("سنضيف تسجيل بيانات المعلمين وتحديد الفصول في الخطوة القادمة.")

        addButton("العودة للإدارة") {
            showAdminDashboard()
        }
    }

    private fun showTeacherDashboard() {
        setupScreen()
        addTitle("حساب المعلم")
        addText("مرحباً بك أيها المعلم")

        addButton("عرض الطلاب") {
            showTeacherStudents()
        }

        addButton("تسجيل الحضور والغياب") {
            showAttendance()
        }

        addButton("تسجيل الخروج") {
            logout()
        }
    }

    private fun showTeacherStudents() {
        setupScreen()
        addTitle("طلاب المعلم")

        if (students.isEmpty()) {
            addText("لا يوجد طلاب مسجلون حالياً.")
        } else {
            students.forEach {
                addText("${it.name} - الصف ${it.grade}")
            }
        }

        addButton("رجوع") {
            showTeacherDashboard()
        }
    }

    private fun showAttendance() {
        setupScreen()
        addTitle("الحضور والغياب")

        if (students.isEmpty()) {
            addText("أضف طلاباً من حساب الإدارة أولاً.")
        }

        students.forEach { student ->
            addText(student.name)

            addButton("حاضر") {
                attendance[student.id] = "حاضر"
                Toast.makeText(this, "تم تسجيل الحضور", Toast.LENGTH_SHORT).show()
            }

            addButton("غائب") {
                attendance[student.id] = "غائب"
                Toast.makeText(this, "تم تسجيل الغياب", Toast.LENGTH_SHORT).show()
            }

            addText("الحالة: ${attendance[student.id] ?: "لم تسجل بعد"}")
        }

        addButton("رجوع") {
            showTeacherDashboard()
        }
    }

    private fun showParentDashboard() {
        setupScreen()
        addTitle("حساب ولي الأمر")
        addText("مرحباً بك في متابعة الأبناء")

        addText("ستظهر هنا بيانات الأبناء المرتبطين بحساب ولي الأمر.")
        addText("حالياً هذه شاشة تجريبية.")

        addButton("تسجيل الخروج") {
            logout()
        }
    }

    private fun showStudentDashboard() {
        setupScreen()
        addTitle("حساب الطالب")
        addText("مرحباً بك في حساب الطالب")

        addButton("جدولي الدراسي") {
            setupScreen()
            addTitle("الجدول الدراسي")
            addText("ستظهر هنا الحصص والمواد الدراسية.")
            addButton("رجوع") {
                showStudentDashboard()
            }
        }

        addButton("درجاتي") {
            setupScreen()
            addTitle("الدرجات")
            addText("ستظهر هنا درجات الطالب.")
            addButton("رجوع") {
                showStudentDashboard()
            }
        }

        addButton("الواجبات") {
            setupScreen()
            addTitle("الواجبات")
            addText("ستظهر هنا الواجبات المدرسية.")
            addButton("رجوع") {
                showStudentDashboard()
            }
        }

        addButton("تسجيل الخروج") {
            logout()
        }
    }

    private fun logout() {
        currentUser = null
        showLogin()
    }
}
