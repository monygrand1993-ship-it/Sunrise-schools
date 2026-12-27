package com.sunrise.school

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.*

data class Student(
    var number: String,
    var name: String,
    var grade: String,
    var parent: String,
    var phone: String
)

class MainActivity : Activity() {

    private val navy = Color.rgb(20, 48, 83)
    private val gold = Color.rgb(211, 158, 59)
    private val bg = Color.rgb(246, 248, 251)

    private val students = mutableListOf<Student>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showLogin()
    }

    private fun makeRoot(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 25, 22, 25)
            setBackgroundColor(bg)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
    }

    private fun label(textValue: String, size: Float = 20f): TextView {
        return TextView(this).apply {
            text = textValue
            textSize = size
            setTextColor(navy)
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 12)
        }
    }

    private fun field(hintText: String): EditText {
        return EditText(this).apply {
            hint = hintText
            textSize = 16f
            setSingleLine(true)
            setPadding(15, 10, 15, 10)
            setBackgroundColor(Color.WHITE)
        }
    }

    private fun button(textValue: String, color: Int = navy): Button {
        return Button(this).apply {
            text = textValue
            textSize = 16f
            setTextColor(Color.WHITE)
            backgroundTintList =
                android.content.res.ColorStateList.valueOf(color)
        }
    }

    private fun addButton(root: LinearLayout, btn: Button) {
        root.addView(
            btn,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 55
            ).apply { bottomMargin = 10 }
        )
    }

    private fun showLogin() {
        val root = makeRoot()
        root.gravity = Gravity.CENTER

        root.addView(label("SUNRISE SCHOOLS", 28f))
        root.addView(label("مدارس صن رايز", 22f))
        root.addView(label("تسجيل الدخول", 25f))

        val username = field("اسم المستخدم")
        val password = field("كلمة المرور")
        password.inputType = 129

        root.addView(username)
        root.addView(password)

        val login = button("دخول")
        addButton(root, login)

        login.setOnClickListener {
            if (username.text.toString().trim() == "admin" &&
                password.text.toString() == "123456") {
                showDashboard()
            } else {
                Toast.makeText(
                    this, "بيانات الدخول غير صحيحة",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
    }

    private fun showDashboard() {
        val root = makeRoot()

        root.addView(label("لوحة تحكم الإدارة", 26f))

        val sections = listOf(
            "إدارة الطلاب",
            "إدارة المعلمين",
            "إدارة الموظفين",
            "الفصول الدراسية",
            "الحضور والغياب",
            "الدرجات والنتائج",
            "الامتحانات",
            "الواجبات",
            "الرسوم والمصروفات",
            "الإعلانات",
            "التقارير"
        )

        for (section in sections) {
            val btn = button(section)
            addButton(root, btn)

            btn.setOnClickListener {
                if (section == "إدارة الطلاب") {
                    showStudents()
                } else {
                    Toast.makeText(
                        this, "سيتم تجهيز القسم لاحقاً",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        val logout = button("تسجيل الخروج", gold)
        addButton(root, logout)
        logout.setOnClickListener { showLogin() }

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
    }

    private fun showStudents() {
        val root = makeRoot()

        root.addView(label("إدارة الطلاب", 25f))

        val search = field("ابحث باسم الطالب أو رقمه")
        root.addView(search)

        val add = button("إضافة طالب جديد", gold)
        addButton(root, add)

        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        root.addView(list)

        fun refresh() {
            list.removeAllViews()

            val query = search.text.toString().trim()

            students.filter {
                it.name.contains(query, true) ||
                it.number.contains(query, true)
            }.forEach { student ->

                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(12, 10, 12, 10)
                    setBackgroundColor(Color.WHITE)
                }

                card.addView(label(student.name, 19f))
                card.addView(label("رقم الطالب: ${student.number}", 14f))
                card.addView(label("الصف: ${student.grade}", 14f))
                card.addView(label("ولي الأمر: ${student.parent}", 14f))
                card.addView(label("الهاتف: ${student.phone}", 14f))

                val edit = button("تعديل البيانات", navy)
                val delete = button("حذف الطالب", Color.RED)

                addButton(card, edit)
                addButton(card, delete)

                edit.setOnClickListener {
                    showStudentForm(student)
                }

                delete.setOnClickListener {
                    students.remove(student)
                    refresh()
                    Toast.makeText(
                        this, "تم حذف الطالب",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                list.addView(
                    card,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = 15 }
                )
            }
        }

        add.setOnClickListener {
            showStudentForm(null)
        }

        search.addTextChangedListener(
            object : android.text.TextWatcher {
                override fun beforeTextChanged(
                    s: CharSequence?, start: Int,
                    count: Int, after: Int
                ) {}

                override fun onTextChanged(
                    s: CharSequence?, start: Int,
                    before: Int, count: Int
                ) {
                    refresh()
                }

                override fun afterTextChanged(
                    s: android.text.Editable?
                ) {}
            }
        )

        val back = button("العودة للوحة الإدارة")
        addButton(root, back)
        back.setOnClickListener { showDashboard() }

        refresh()

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
    }

    private fun showStudentForm(student: Student?) {
        val root = makeRoot()

        root.addView(
            label(
                if (student == null) "إضافة طالب جديد"
                else "تعديل بيانات الطالب", 24f
            )
        )

        val number = field("رقم الطالب")
        val name = field("اسم الطالب الكامل")
        val grade = field("الصف الدراسي")
        val parent = field("اسم ولي الأمر")
        val phone = field("رقم هاتف ولي الأمر")

        number.setText(student?.number ?: "")
        name.setText(student?.name ?: "")
        grade.setText(student?.grade ?: "")
        parent.setText(student?.parent ?: "")
        phone.setText(student?.phone ?: "")

        root.addView(number)
        root.addView(name)
        root.addView(grade)
        root.addView(parent)
        root.addView(phone)

        val save = button("حفظ البيانات", gold)
        addButton(root, save)

        val cancel = button("إلغاء")
        addButton(root, cancel)

        save.setOnClickListener {
            val n = number.text.toString().trim()
            val nm = name.text.toString().trim()
            val g = grade.text.toString().trim()
            val p = parent.text.toString().trim()
            val ph = phone.text.toString().trim()

            if (n.isEmpty() || nm.isEmpty() ||
                g.isEmpty() || p.isEmpty() || ph.isEmpty()) {
                Toast.makeText(
                    this, "يرجى إكمال جميع البيانات",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            val duplicate = students.any {
                it.number == n && it !== student
            }

            if (duplicate) {
                Toast.makeText(
                    this, "رقم الطالب مستخدم مسبقاً",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            if (student == null) {
                students.add(Student(n, nm, g, p, ph))
            } else {
                student.number = n
                student.name = nm
                student.grade = g
                student.parent = p
                student.phone = ph
            }

            Toast.makeText(
                this, "تم حفظ بيانات الطالب",
                Toast.LENGTH_SHORT
            ).show()

            showStudents()
        }

        cancel.setOnClickListener { showStudents() }

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
    }
}
