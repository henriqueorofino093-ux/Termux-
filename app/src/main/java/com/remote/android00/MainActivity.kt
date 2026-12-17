package com.remote.android00

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var root: FrameLayout

    private var logado = false
    private var aba = 0
    private var conectado = false

    private lateinit var keyInput: EditText
    private lateinit var msg: TextView
    private lateinit var msgBox: LinearLayout
    private var keyVisivel = true

    private lateinit var conteudo: FrameLayout
    private lateinit var navLaunch: LinearLayout
    private lateinit var navSettings: LinearLayout

    private val ffPackages = listOf("com.dts.freefireth", "com.dts.freefiremax", "com.tencent.ig")

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun round(color: Int, radiusDp: Int, strokeColor: Int? = null, strokeDp: Int = 1): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(color)
            cornerRadius = dp(radiusDp).toFloat()
            if (strokeColor != null) setStroke(dp(strokeDp), strokeColor)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.BLACK
        root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        setContentView(root)
        mostrarLogin()
    }

    // ---------------- LOGIN ----------------
    private fun mostrarLogin() {
        root.removeAllViews()
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(Color.BLACK)
            setPadding(dp(28), dp(70), dp(28), dp(28))
        }

        val titulo = TextView(this).apply {
            text = "EXTERNAL\nREMOTE"
            setTextColor(Color.WHITE)
            textSize = 32f
            gravity = Gravity.CENTER
            letterSpacing = 0.18f
            setLineSpacing(dp(2).toFloat(), 1f)
        }
        container.addView(titulo, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        container.addView(View(this), LinearLayout.LayoutParams(1, dp(40)))

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = round(Color.parseColor("#1B1B1B"), 10)
            setPadding(dp(20), dp(26), dp(20), dp(26))
        }

        card.addView(TextView(this).apply {
            text = "BEM-VINDO"
            setTextColor(Color.WHITE)
            textSize = 22f
            letterSpacing = 0.08f
        })
        card.addView(View(this), LinearLayout.LayoutParams(1, dp(18)))

        val inputRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = round(Color.parseColor("#0E0E0E"), 10, Color.parseColor("#333333"), 1)
            setPadding(dp(14), dp(6), dp(6), dp(6))
        }

        keyInput = EditText(this).apply {
            hint = "BASICAND-XX-XXXXXXXXXXXX"
            setHintTextColor(Color.parseColor("#555555"))
            setTextColor(Color.WHITE)
            textSize = 16f
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            setBackgroundColor(Color.TRANSPARENT)
            isSingleLine = true
        }
        inputRow.addView(keyInput, LinearLayout.LayoutParams(0, dp(52), 1f))

        val btnVer = TextView(this).apply {
            text = "VER"
            setTextColor(Color.parseColor("#BBBBBB"))
            textSize = 13f
            gravity = Gravity.CENTER
            background = round(Color.parseColor("#161616"), 8, Color.parseColor("#333333"), 1)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        btnVer.setOnClickListener {
            keyVisivel = !keyVisivel
            keyInput.inputType = if (keyVisivel)
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            else
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            keyInput.setSelection(keyInput.text.length)
        }
        inputRow.addView(btnVer, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(6) })

        val btnColar = TextView(this).apply {
            text = "COLAR"
            setTextColor(Color.parseColor("#BBBBBB"))
            textSize = 13f
            gravity = Gravity.CENTER
            background = round(Color.parseColor("#161616"), 8, Color.parseColor("#333333"), 1)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        btnColar.setOnClickListener {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val txt = cm.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString() ?: ""
            keyInput.setText(txt.trim())
            keyInput.setSelection(keyInput.text.length)
        }
        inputRow.addView(btnColar, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(6) })

        card.addView(inputRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        card.addView(View(this), LinearLayout.LayoutParams(1, dp(16)))

        val btnAcessar = Button(this).apply {
            text = "ACESSAR"
            setTextColor(Color.BLACK)
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.05f
            isAllCaps = true
            background = round(Color.WHITE, 14)
            stateListAnimator = null
        }
        btnAcessar.setOnClickListener { tentarAcessar() }
        card.addView(btnAcessar, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(58)))
        card.addView(View(this), LinearLayout.LayoutParams(1, dp(12)))

        msgBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = round(Color.parseColor("#0E0E0E"), 10, Color.parseColor("#2A2A2A"), 1)
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        msg = TextView(this).apply {
            text = "Resgate sua key no site primeiro."
            setTextColor(Color.parseColor("#D9534F"))
            textSize = 14f
            gravity = Gravity.CENTER
        }
        msgBox.addView(msg)
        card.addView(msgBox, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        container.addView(card, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        container.addView(View(this), LinearLayout.LayoutParams(1, dp(40)))

        val androidId = Settings.Secure.getString(contentResolver, Settings.Secure.ANDROID_ID)?.uppercase() ?: "DESCONHECIDO"
        container.addView(TextView(this).apply {
            text = "Identificador deste aparelho"
            setTextColor(Color.parseColor("#888888"))
            textSize = 14f
            gravity = Gravity.CENTER
        })
        container.addView(TextView(this).apply {
            text = androidId
            setTextColor(Color.parseColor("#888888"))
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, 0)
            letterSpacing = 0.05f
        })

        root.addView(container)
    }

    private fun tentarAcessar() {
        val key = keyInput.text.toString().trim().uppercase()
        if (key.isEmpty()) { mostrarErro("Digite sua key primeiro."); return }
        if (key.length < 10) { mostrarErro("Key inválida. Formato: BASICAND-XX-XXXXXXXXXXXX"); return }
        val regex = Regex("^[A-Z0-9]+-[A-Z0-9]{2}-[A-F0-9]{12}$")
        if (!regex.matches(key)) { mostrarErro("Resgate sua key no site primeiro."); return }
        logado = true
        mostrarMain()
    }

    private fun mostrarErro(t: String) {
        msg.text = t
        msg.setTextColor(Color.parseColor("#D9534F"))
        msgBox.background = round(Color.parseColor("#0E0E0E"), 10, Color.parseColor("#2A2A2A"), 1)
    }

    // ---------------- MAIN ----------------
    private fun mostrarMain() {
        root.removeAllViews()
        val container = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }

        conteudo = FrameLayout(this)
        container.addView(conteudo, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = round(Color.parseColor("#141414"), 30, Color.parseColor("#222222"), 1)
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }

        navLaunch = buildNavItem("▶", "Launch") { selecionarAba(0) }
        navSettings = buildNavItem("⚙", "Settings") { selecionarAba(1) }
        nav.addView(navLaunch, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(4) })
        nav.addView(navSettings, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(4) })

        val navLp = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM).apply {
            marginStart = dp(24); marginEnd = dp(24); bottomMargin = dp(24)
        }
        container.addView(nav, navLp)
        root.addView(container)
        selecionarAba(0)
    }

    private fun buildNavItem(icone: String, label: String, onClick: () -> Unit): LinearLayout {
        val item = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(8))
            setOnClickListener { onClick() }
        }
        item.addView(TextView(this).apply {
            text = icone
            textSize = 18f
            gravity = Gravity.CENTER
        })
        item.addView(TextView(this).apply {
            text = label
            textSize = 11f
            gravity = Gravity.CENTER
        })
        return item
    }

    private fun selecionarAba(index: Int) {
        aba = index
        atualizarNav()
        conteudo.removeAllViews()
        if (index == 0) mostrarAbaLaunch() else mostrarAbaSettings()
    }

    private fun atualizarNav() {
        fun apply(item: LinearLayout, ativo: Boolean) {
            val c = if (ativo) Color.WHITE else Color.parseColor("#777777")
            (item.getChildAt(0) as TextView).setTextColor(c)
            (item.getChildAt(1) as TextView).setTextColor(c)
        }
        apply(navLaunch, aba == 0)
        apply(navSettings, aba == 1)
    }

    private fun topo(parent: LinearLayout) {
        parent.addView(TextView(this).apply {
            text = "EXTERNAL REMOTE"
            setTextColor(Color.WHITE)
            textSize = 20f
            letterSpacing = 0.12f
        }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(24) })
    }

    // ---------------- LAUNCH ----------------
    private fun mostrarAbaLaunch() {
        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(48), dp(24), dp(140))
        }
        scroll.addView(col)
        topo(col)

        var pkg: String? = null
        var versao: String? = null
        for (p in ffPackages) {
            try {
                val pi = packageManager.getPackageInfo(p, 0)
                pkg = p; versao = pi.versionName; break
            } catch (_: Exception) {}
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = round(Color.parseColor("#1B1B1B"), 12, Color.parseColor("#262626"), 1)
            setPadding(dp(18), dp(18), dp(18), dp(18))
        }
        card.addView(TextView(this).apply {
            text = "FREE FIRE"
            setTextColor(Color.WHITE)
            textSize = 14f
            letterSpacing = 0.05f
        })
        card.addView(TextView(this).apply {
            text = if (versao != null) "Instalado ($versao)" else "Não instalado"
            setTextColor(if (versao != null) Color.parseColor("#4CAF50") else Color.parseColor("#D9534F"))
            textSize = 13f
            setPadding(0, dp(6), 0, 0)
        })
        col.addView(card, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        col.addView(View(this), LinearLayout.LayoutParams(1, dp(20)))

        val statusLbl = TextView(this).apply {
            text = ""
            setTextColor(Color.parseColor("#888888"))
            textSize = 13f
            gravity = Gravity.CENTER
        }

        val launch = Button(this).apply {
            text = "▶  LAUNCH"
            setTextColor(Color.BLACK)
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.1f
            background = round(Color.WHITE, 14)
            stateListAnimator = null
        }
        launch.setOnClickListener {
            if (pkg == null) { statusLbl.text = "Free Fire não instalado"; return@setOnClickListener }
            statusLbl.text = "Preparando..."
            val intent = packageManager.getLaunchIntentForPackage(pkg)
            if (intent != null) {
                statusLbl.text = "Abrindo..."
                startActivity(intent)
            } else {
                statusLbl.text = "Não foi possível abrir."
            }
        }
        col.addView(launch, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(58)))
        col.addView(statusLbl, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) })

        conteudo.addView(scroll)
    }

    // ---------------- SETTINGS ----------------
    private fun mostrarAbaSettings() {
        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(48), dp(24), dp(160))
        }
        scroll.addView(col)
        topo(col)

        // PAREAMENTO POR WI-FI
        col.addView(TextView(this).apply {
            text = "PAREAMENTO POR WI-FI"
            setTextColor(Color.WHITE)
            textSize = 15f
            letterSpacing = 0.05f
        })
        col.addView(TextView(this).apply {
            text = "Ative a Depuração sem fio e conecte-se para continuar."
            setTextColor(Color.parseColor("#888888"))
            textSize = 13f
            setPadding(0, dp(6), 0, dp(12))
        })

        val statusBox = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = round(Color.parseColor("#1B1B1B"), 12, Color.parseColor("#262626"), 1)
            setPadding(dp(14), dp(16), dp(14), dp(16))
        }
        val statusDot = TextView(this).apply {
            text = "● "
            textSize = 14f
        }
        val statusTxt = TextView(this).apply {
            textSize = 14f
        }
        statusBox.addView(statusDot)
        statusBox.addView(statusTxt)
        col.addView(statusBox, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        fun atualizarStatus() {
            if (conectado) {
                statusDot.setTextColor(Color.parseColor("#4CAF50"))
                statusTxt.text = "Conectado"
                statusTxt.setTextColor(Color.parseColor("#4CAF50"))
            } else {
                statusDot.setTextColor(Color.parseColor("#D9534F"))
                statusTxt.text = "Desconectado"
                statusTxt.setTextColor(Color.parseColor("#D9534F"))
            }
        }
        atualizarStatus()

        col.addView(View(this), LinearLayout.LayoutParams(1, dp(28)))

        // BYPASS
        col.addView(TextView(this).apply {
            text = "BYPASS"
            setTextColor(Color.WHITE)
            textSize = 15f
            letterSpacing = 0.05f
        })
        col.addView(TextView(this).apply {
            text = "Remove o loader do jogo, limpa registros do sistema e desinstala o app."
            setTextColor(Color.parseColor("#888888"))
            textSize = 13f
            setPadding(0, dp(6), 0, dp(12))
        })

        val btnBypass = Button(this).apply {
            text = "EXECUTAR BYPASS"
            setTextColor(Color.parseColor("#D9534F"))
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.05f
            background = round(Color.parseColor("#0E0E0E"), 12, Color.parseColor("#D9534F"), 1)
            stateListAnimator = null
        }
        btnBypass.setOnClickListener {
            Toast.makeText(this, "Bypass executado (stub)", Toast.LENGTH_SHORT).show()
        }
        col.addView(btnBypass, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(52)))

        col.addView(View(this), LinearLayout.LayoutParams(1, dp(28)))

        // COMO ATIVAR
        col.addView(TextView(this).apply {
            text = "COMO ATIVAR"
            setTextColor(Color.WHITE)
            textSize = 15f
            letterSpacing = 0.05f
        })
        val passos = listOf(
            "1. Abra Configurações > Opções do desenvolvedor",
            "2. Ative \"Depuração sem fio\"",
            "3. Toque em \"Parear dispositivo com código\"",
            "4. Digite abaixo o código de 6 dígitos"
        )
        passos.forEach { p ->
            col.addView(TextView(this).apply {
                text = p
                setTextColor(Color.parseColor("#AAAAAA"))
                textSize = 13f
                setPadding(0, dp(4), 0, dp(4))
            })
        }

        col.addView(View(this), LinearLayout.LayoutParams(1, dp(16)))

        // botões dividir tela / notificação
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val btnDividir = Button(this).apply {
            text = "DIVIDIR TELA"
            setTextColor(Color.parseColor("#CCCCCC"))
            textSize = 12f
            background = round(Color.parseColor("#161616"), 12, Color.parseColor("#333333"), 1)
            stateListAnimator = null
        }
        btnDividir.setOnClickListener { abrirDepuracaoWiFi() }

        val btnNotif = Button(this).apply {
            text = "NOTIFICAÇÃO"
            setTextColor(Color.parseColor("#CCCCCC"))
            textSize = 12f
            background = round(Color.parseColor("#161616"), 12, Color.parseColor("#333333"), 1)
            stateListAnimator = null
        }
        btnNotif.setOnClickListener { abrirConfigNotificacao() }

        row.addView(btnDividir, LinearLayout.LayoutParams(0, dp(52), 1f).apply { marginEnd = dp(6) })
        row.addView(btnNotif, LinearLayout.LayoutParams(0, dp(52), 1f).apply { marginStart = dp(6) })
        col.addView(row, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        col.addView(TextView(this).apply {
            text = "Divida a tela com as Configurações para consultar o código enquanto o digita aqui."
            setTextColor(Color.parseColor("#777777"))
            textSize = 12f
            setPadding(0, dp(10), 0, 0)
        })

        col.addView(View(this), LinearLayout.LayoutParams(1, dp(28)))

        // Código de Pareamento
        col.addView(TextView(this).apply {
            text = "Código de Pareamento"
            setTextColor(Color.WHITE)
            textSize = 15f
        })

        val codeInput = EditText(this).apply {
            hint = "0 0 0 0 0 0"
            setHintTextColor(Color.parseColor("#444444"))
            setTextColor(Color.WHITE)
            textSize = 26f
            letterSpacing = 0.35f
            gravity = Gravity.CENTER
            inputType = InputType.TYPE_CLASS_NUMBER
            background = round(Color.parseColor("#0E0E0E"), 12, Color.parseColor("#333333"), 1)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            isSingleLine = true
            filters = arrayOf(android.text.InputFilter.LengthFilter(6))
        }
        col.addView(codeInput, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(64)).apply { topMargin = dp(10) })

        val contador = TextView(this).apply {
            text = "0/6"
            setTextColor(Color.parseColor("#888888"))
            textSize = 13f
            gravity = Gravity.END
            setPadding(0, dp(6), 0, 0)
        }
        col.addView(contador, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val btnConectar = Button(this).apply {
            text = "CONECTAR"
            setTextColor(Color.BLACK)
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.05f
            background = round(Color.WHITE, 14)
            stateListAnimator = null
            visibility = View.GONE
        }
        val btnDesconectar = Button(this).apply {
            text = "DESCONECTAR"
            setTextColor(Color.parseColor("#D9534F"))
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            background = round(Color.parseColor("#0E0E0E"), 14, Color.parseColor("#D9534F"), 1)
            stateListAnimator = null
            visibility = View.GONE
        }
        val btnSair = TextView(this).apply {
            text = "SAIR DA CONTA"
            setTextColor(Color.parseColor("#888888"))
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(0, dp(16), 0, dp(16))
        }

        codeInput.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                val len = s?.length ?: 0
                contador.text = "$len/6"
                if (len == 6 && !conectado) {
                    btnConectar.visibility = View.VISIBLE
                    btnDesconectar.visibility = View.GONE
                } else if (!conectado) {
                    btnConectar.visibility = View.GONE
                }
            }
        })

        btnConectar.setOnClickListener {
            conectado = true
            atualizarStatus()
            btnConectar.visibility = View.GONE
            btnDesconectar.visibility = View.VISIBLE
            codeInput.setText("")
            Toast.makeText(this, "Conectado (stub — ADB real na próxima fase)", Toast.LENGTH_SHORT).show()
        }

        btnDesconectar.setOnClickListener {
            conectado = false
            atualizarStatus()
            btnDesconectar.visibility = View.GONE
            btnConectar.visibility = View.GONE
        }

        btnSair.setOnClickListener {
            logado = false
            conectado = false
            mostrarLogin()
        }

        col.addView(btnConectar, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(56)).apply { topMargin = dp(20) })
        col.addView(btnDesconectar, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(52)).apply { topMargin = dp(20) })
        col.addView(btnSair, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        conteudo.addView(scroll)
    }

    private fun abrirDepuracaoWiFi() {
        val intent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
        try {
            val opts = android.app.ActivityOptions.makeBasic()
            val m = android.app.ActivityOptions::class.java.getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType)
            m.invoke(opts, 3)
            startActivity(intent, opts.toBundle())
        } catch (_: Exception) {
            try { startActivity(intent) } catch (_: Exception) {
                Toast.makeText(this, "Abra Configurações > Opções do desenvolvedor", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun abrirConfigNotificacao() {
        try {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            intent.putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "Abra Configurações > Apps > Notificações", Toast.LENGTH_LONG).show()
        }
    }
}
