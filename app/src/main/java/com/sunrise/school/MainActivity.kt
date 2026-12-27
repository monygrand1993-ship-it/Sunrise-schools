package com.sunrise.school

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {

    private val navy = Color.rgb(20, 48, 83)
    private val gold = Color.rgb(211, 158, 59)
    private val pageBackgroundColor = Color.rgb(246, 248, 251)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showLogin()
    }

    private fun showLogin() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 35, 28, 35)
            setBackgroundColor(pageBackgroundColor)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val title = TextView(this).apply {
            text = "SUNRISE SCHOOLS"
            textSize = 29f
            setTextColor(navy)
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }

        val subtitle = TextView(this).apply {
            text = "مدارس صن رايز"
            textSize = 20f
            setTextColor(gold)
            gravity = Gravity.CENTER
        }

        val welcome = TextView(this).apply {
            text = "مرحباً بك"
            textSize = 25f
            setTextColor(navy)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, 45, 0, 8)
        }

        val description = TextView(this).apply {
            text = "يرجى تسجيل الدخول للمتابعة"
            textSize = 15f
            setTextColor(Color.DKGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 28)
        }

        val username = EditText(this).apply {
            hint = "اسم المستخدم"
            textSize = 16f
            setSingleLine(true)
            setPadding(16, 14, 16, 14)
            textDirection = View.TEXT_DIRECTION_RTL
            setBackgroundColor(Color.WHITE)
        }

        val password = EditText(this).apply {
            hint = "كلمة المرور"
            textSize = 16f
            setSingleLine(true)
            inputType = 129
            setPadding(16, 14, 16, 14)
            textDirection = View.TEXT_DIRECTION_RTL
            setBackgroundColor(Color.WHITE)
        }

        val showPassword = CheckBox(this).apply {
            text = "إظهار كلمة المرور"
            setTextColor(navy)
            buttonTintList =
                android.content.res.ColorStateList.valueOf(gold)
        }

        showPassword.setOnCheckedChangeListener { _, checked ->
            password.inputType = if (checked) 1 else 129
            password.setSelection(password.text.length)
        }

        val login = Button(this).apply {
            text = "تسجيل الدخول"
            textSize = 17f
            setTextColor(Color.WHITE)
            backgroundTintList =
                android.content.res.ColorStateList.valueOf(navy)
        }

        val footer = TextView(this).apply {
            text = "نظام إدارة مدارس صن رايز"
            textSize = 12f
            setTextColor(Color.GRAY)
            gravity = Gravity.CENTER
            setPadding(0, 35, 0, 0)
        }

        root.addView(title)
        root.addView(subtitle)
        root.addView(welcome)
        root.addView(description)
        root.addView(username, fieldParams())
        root.addView(password, fieldParams())
        root.addView(showPassword)

        root.addView(
            login,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                55
            ).apply {
                topMargin = 24
            }
        )

        root.addView(footer)

        login.setOnClickListener {
            val user = username.text.toString().trim()
            val pass = password.text.toString()

            if (user == "admin" && pass == "123456") {
                showDashboard()
            } else {
                Toast.makeText(
                    this,
                    "اسم المستخدم أو كلمة المرور غير صحيحة",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
    }

    private fun fieldParams(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            55
        ).apply {
            bottomMargin = 14
        }
    }

    private fun showDashboard() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 35, 22, 22)
            setBackgroundColor(pageBackgroundColor)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val header = TextView(this).apply {
            text = "لوحة تحكم الإدارة"
            textSize = 25f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(navy)
            gravity = Gravity.CENTER
            setPadding(0, 10, 0, 25)
        }

        root.addView(header)

        val sections = listOf(
            "الطلاب",
            "المعلمون",
            "الموظفون",
            "الفصول الدراسية",
            "الحضور والغياب",
            "الدرجات والنتائج",
            "الامتحانات",
            "الواجبات",
            "الرسوم والمصروفات",
            "الإعلانات",
            "التقارير",
            "الإعدادات"
        )

        for (section in sections) {
            val button = Button(this).apply {
                text = section
                textSize = 16f
                setTextColor(navy)
                backgroundTintList =
                    android.content.res.ColorStateList.valueOf(Color.WHITE)
            }

            root.addView(
                button,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    55
                ).apply {
                    bottomMargin = 9
                }
            )

            button.setOnClickListener {
                Toast.makeText(
                    this,
                    "سيتم تجهيز قسم $section",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        val logout = Button(this).apply {
            text = "تسجيل الخروج"
            setTextColor(Color.WHITE)
            backgroundTintList =
                android.content.res.ColorStateList.valueOf(navy)
        }

        root.addView(
            logout,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                55
            )
        )

        logout.setOnClickListener {
            showLogin()
        }

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
    }
}
