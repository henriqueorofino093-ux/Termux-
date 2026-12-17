package com.remote.android00

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tv = TextView(this)
        tv.text = "Termux\n\nremote android 00 (fase 1)"
        tv.textSize = 24f
        setContentView(tv)
    }
}
