package com.agricolae.applediseasemobile

import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircle
    import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // Modern Green Theme for Apple Disease
            val appleGreenColorScheme = lightColorScheme(
                primary = Color(0xFF2E7D32),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFA5D6A7),
                onPrimaryContainer = Color(0xFF003300),
                secondary = Color(0xFF558B2F),
                onSecondary = Color.White,
                surfaceVariant = Color(0xFFE8F5E9),
                onSurfaceVariant = Color(0xFF1B5E20),
                background = Color(0xFFF1F8E9)
            )

            MaterialTheme(colorScheme = appleGreenColorScheme) {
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

// Helper for Camera File Creation
fun Context.createImageFile(): File {
    val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
    return File.createTempFile("JPEG_${timeStamp}_", ".jpg", cacheDir)
}

fun translateDiagnosis(context: Context, englishDiagnosis: String): String {
    return when(englishDiagnosis) {
        "Powdery_Mildew" -> context.getString(R.string.disease_powdery_mildew)
        "Altenaria_Leaf_Spot" -> context.getString(R.string.disease_altenaria_leaf_spot)
        "Apple_scab" -> context.getString(R.string.disease_apple_scab)
        "Black_rot" -> context.getString(R.string.disease_black_rot)
        "Cedar_apple_rust" -> context.getString(R.string.disease_cedar_apple_rust)
        "Healthy" -> context.getString(R.string.disease_healthy)
        else -> context.getString(R.string.disease_unknown)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TehisEkrani() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val apiService = remember { ApiService.create() }

    var sonucMetni by remember { mutableStateOf(context.getString(R.string.please_select_image)) }
    var guvenMetni by remember { mutableStateOf("") }
    var yukleniyorMu by remember { mutableStateOf(false) }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var currentPhotoUri by remember { mutableStateOf<Uri?>(null) }

    // Upload logic
    val uploadImage = { uri: Uri ->
        imageUri = uri
        yukleniyorMu = true
        sonucMetni = context.getString(R.string.uploading_image)
        guvenMetni = ""

        coroutineScope.launch {
            try {
                val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
                val resimBytes = inputStream?.readBytes()
                inputStream?.close()
                if (resimBytes != null) {
                    val mediaType = "image/jpeg".toMediaTypeOrNull()
                    val requestFile = resimBytes.toRequestBody(mediaType)
                    val body = MultipartBody.Part.createFormData("file", "yaprak.jpg", requestFile)

                    val response = apiService.resmiYukle(body)

                    if (response.isSuccessful && response.body() != null) {
                        val analiz = response.body()!!
                        val translatedName = translateDiagnosis(context, analiz.hastalik_adi)
                        sonucMetni = context.getString(R.string.diagnosis_result, translatedName)
                        guvenMetni = context.getString(R.string.confidence_score, analiz.dogruluk_orani)
                    } else {
                        sonucMetni = context.getString(R.string.error_server)
                    }
                } else {
                    sonucMetni = context.getString(R.string.error_reading_image)
                }
            } catch (e: Exception) {
                sonucMetni = context.getString(R.string.error_connection, e.localizedMessage)
            } finally {
                yukleniyorMu = false
            }
        }
    }

    // Gallery Launcher
    val galeriLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { uploadImage(it) }
    }

    // Camera Launcher
    val kameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            currentPhotoUri?.let { uploadImage(it) }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { 
                    Text(
                        text = stringResource(R.string.app_title), 
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    ) 
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    ) { icBosluk ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(icBosluk)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Image Preview Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                if (imageUri != null) {
                    AsyncImage(
                        model = imageUri,
                        contentDescription = "Selected Leaf",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.AddCircle,
                        contentDescription = "No image",
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.5f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Loading or Result Card
            if (yukleniyorMu) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = sonucMetni, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = sonucMetni, 
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (guvenMetni.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = guvenMetni, 
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Button(
                    onClick = {
                        val photoFile = context.createImageFile()
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.provider",
                            photoFile
                        )
                        currentPhotoUri = uri
                        kameraLauncher.launch(uri)
                    },
                    enabled = !yukleniyorMu,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(stringResource(R.string.take_photo), style = MaterialTheme.typography.titleMedium)
                }

                FilledTonalButton(
                    onClick = { galeriLauncher.launch("image/*") },
                    enabled = !yukleniyorMu,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(stringResource(R.string.select_gallery), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}