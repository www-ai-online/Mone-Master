package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Lanka Type", appName)
  }

  @Test
  fun `top bar style manager persists color border key text color and right dot color`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val style = com.example.fmsinhalakeyboard.TopBarStyle(
      bgColor = android.graphics.Color.parseColor("#0F4C81"),
      borderEnabled = true,
      borderColor = android.graphics.Color.parseColor("#FACC15"),
      borderWidthPx = 4,
      iconTint = android.graphics.Color.WHITE,
      keyTextColor = android.graphics.Color.parseColor("#38BDF8"),
      rightDotColor = android.graphics.Color.parseColor("#F43F5E"),
      useCustomBgColor = true,
      useCustomKeyTextColor = true,
      useCustomRightDotColor = true
    )
    com.example.fmsinhalakeyboard.TopBarStyleManager.saveStyle(context, style)
    val loaded = com.example.fmsinhalakeyboard.TopBarStyleManager.getStyle(context)
    assertEquals(style, loaded)
  }

  @Test
  fun `fm bindumathi font loads from resources`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val font = androidx.core.content.res.ResourcesCompat.getFont(context, R.font.fm_bindumathi)
    org.junit.Assert.assertNotNull(font)
    val fontBindu = androidx.core.content.res.ResourcesCompat.getFont(context, R.font.fm_bindu)
    org.junit.Assert.assertNotNull(fontBindu)
  }
}
