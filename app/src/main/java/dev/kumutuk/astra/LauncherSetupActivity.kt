package dev.kumutuk.astra

import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * First-run entry only. Android launches MainActivity separately after this
 * Activity obtains the HOME role, keeping setup out of the HOME task.
 */
class LauncherSetupActivity : ComponentActivity() {
    private var requestInFlight = false

    private val homeRoleRequest = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        requestInFlight = false
        if (isHomeRoleHeld()) {
            enterSystemHome()
        } else {
            Toast.makeText(
                this,
                "Astra varsayılan ana ekran olarak seçilmedi.",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AstraTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "Astra Launcher",
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Astra'yı telefonunun varsayılan ana ekranı yapmak için devam et.",
                            modifier = Modifier.padding(top = 14.dp, bottom = 24.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Button(onClick = ::requestHomeRole) {
                            Text("Varsayılan ana ekran olarak ayarla")
                        }
                    }
                }
            }
        }

        if (isHomeRoleHeld()) {
            window.decorView.post { enterSystemHome() }
        } else if (
            getSystemService(RoleManager::class.java)
                ?.isRoleAvailable(RoleManager.ROLE_HOME) != true
        ) {
            Toast.makeText(
                this,
                "Bu cihazda Android varsayılan ana ekran seçimi kullanılamıyor.",
                Toast.LENGTH_LONG,
            ).show()
            finish()
        }
    }

    private fun requestHomeRole() {
        if (requestInFlight) return
        val roleManager = getSystemService(RoleManager::class.java)
        when {
            roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true -> enterSystemHome()
            roleManager?.isRoleAvailable(RoleManager.ROLE_HOME) != true -> {
                Toast.makeText(
                    this,
                    "Bu cihazda Android varsayılan ana ekran seçimi kullanılamıyor.",
                    Toast.LENGTH_LONG,
                ).show()
                finish()
            }
            else -> {
                requestInFlight = true
                homeRoleRequest.launch(
                    roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME),
                )
            }
        }
    }

    private fun isHomeRoleHeld(): Boolean =
        getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_HOME) == true

    private fun enterSystemHome() {
        disableSetupEntry()
        startActivity(
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        finish()
    }

    private fun disableSetupEntry() {
        val setupActivity = ComponentName(this, LauncherSetupActivity::class.java)
        if (
            packageManager.getComponentEnabledSetting(setupActivity) !=
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        ) {
            packageManager.setComponentEnabledSetting(
                setupActivity,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP,
            )
        }
    }
}
