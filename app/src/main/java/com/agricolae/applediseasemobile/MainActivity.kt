package com.agricolae.applediseasemobile

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import okhttp3.MediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import java.io.InputStream

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    TehisEkrani()
                }
            }
        }
    }
}

@Composable
fun TehisEkrani() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // API Servisimizi tek seferlik oluşturuyoruz
    val apiService = remember { ApiService.create() }

    // Ekran durumları (State)
    var sonucMetni by remember { mutableStateOf("Lütfen bir yaprak fotoğrafı seçin.") }
    var guvenMetni by remember { mutableStateOf("") }
    var yukleniyorMu by remember { mutableStateOf(false) }

    // Galeriden resim seçme sihirbazı (Launcher)
    val galeriLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { secilenUri ->
            yukleniyorMu = true
            sonucMetni = "Resim Render sunucusuna gönderiliyor..."
            guvenMetni = ""

            coroutineScope.launch {
                try {
                    // Seçilen resmi byte dizisine (ByteArray) çeviriyoruz
                    val inputStream: InputStream? = context.contentResolver.openInputStream(secilenUri)
                    val resimBytes = inputStream?.readBytes()
                    inputStream?.close()

                    if (resimBytes != null) {
                        // Retrofit'in beklediği MultipartBody formatına hazırlıyoruz
                        val mediaType = MediaType.parse("image/jpeg")
                        val requestFile = RequestBody.create(mediaType, resimBytes)
                        val body = MultipartBody.Part.createFormData("file", "yaprak.jpg", requestFile)

                        // İstek fırlatılıyor
                        val response = apiService.resmiYukle(body)

                        if (response.isSuccessful && response.body() != null) {
                            val analiz = response.body()!!
                            sonucMetni = "Teşhis: ${analiz.hastalik_adi}"
                            guvenMetni = "Doğruluk Oranı: %${analiz.dogruluk_orani}"
                        } else {
                            sonucMetni = "Hata: Sunucu resmi analiz edemedi."
                        }
                    } else {
                        sonucMetni = "Hata: Resim okunurken bir sorun oluştu."
                    }
                } catch (e: Exception) {
                    sonucMetni = "Bağlantı Hatası: ${e.localizedMessage}"
                } finally {
                    yukleniyorMu = false
                }
            }
        }
    }

    Scaffold { icBosluk ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(icBosluk)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Elma Hastalığı Teşhis AI",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(40.dp))

            // Yükleniyor Döngeci
            if (yukleniyorMu) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Sonuçları Gösteren Kart
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(text = sonucMetni, style = MaterialTheme.typography.titleLarge)
                    if (guvenMetni.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = guvenMetni, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            // Fotoğraf Seçim Butonu
            Button(
                onClick = { galeriLauncher.launch("image/*") },
                enabled = !yukleniyorMu,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(55.dp)
            ) {
                Text("Galeriden Yaprak Seç", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}