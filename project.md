# TinderMirror v2 — Cliente Nativo Android

## Conceito

App Android nativo que se comunica **diretamente** com a API do Tinder (`api.gotinder.com`), sem proxy, sem VPN, sem root. O token de autenticação é capturado uma única vez via Tinder Web (DevTools do navegador), colado no app, e a partir daí o app espelha todos os dados localmente, executa automações e exibe um dashboard integrado — tudo rodando no celular.

> **Disclaimer:** Uso pessoal e educacional. APIs não-oficiais podem violar os ToS do Tinder e resultar em ban. Prossiga por sua conta e risco.

---

## Por que essa abordagem?

| Abordagem                 | RAM       | CPU       | Bateria    | Root    | PC      | Complexidade |
| ------------------------- | --------- | --------- | ---------- | ------- | ------- | ------------ |
| mitmproxy + PC            | Alta      | Médio     | Alta (VPN) | Sim     | Sim     | Alta         |
| VPNService local          | Média     | Alto      | Alta       | Não     | Não     | Muito alta   |
| **Cliente direto da API** | **Baixa** | **Baixo** | **Baixa**  | **Não** | **Não** | **Média**    |

O cliente direto elimina toda a camada de interceptação. Não há proxy, não há overhead de TLS MITM, não há VPN drenando bateria. O app faz exatamente o que o Tinder faz: requests HTTP para `api.gotinder.com` com o auth token.

---

## Arquitetura

```
┌──────────────────────────────────────────────────────┐
│                  TinderMirror App                     │
│                                                      │
│  ┌──────────────┐                                    │
│  │  Auth Module  │  Token colado via Tinder Web       │
│  │  (Secure      │  DevTools → X-Auth-Token           │
│  │   Storage)    │                                    │
│  └──────┬───────┘                                    │
│         │                                            │
│  ┌──────▼────────────────────────────────────────┐   │
│  │           Tinder API Client (OkHttp)           │   │
│  │  GET /v2/matches  POST /user/matches/{id}      │   │
│  │  GET /v2/recs/core  POST /like/{id}            │   │
│  │  GET /updates  GET /v2/profile                 │   │
│  └──────┬────────────────────────────────────────┘   │
│         │                                            │
│  ┌──────▼───────┐    ┌───────────────────────────┐   │
│  │  Room DB      │◄──│  Sync Engine               │   │
│  │  (SQLite)     │   │  (Coroutines + Flow)       │   │
│  └──────┬───────┘    └───────────────────────────┘   │
│         │                                            │
│  ┌──────▼───────┐    ┌───────────────────────────┐   │
│  │  WorkManager  │───►│  Automation Engine         │   │
│  │  (Cron tasks) │   │  - Auto-reply (regras)     │   │
│  └──────────────┘    │  - Notificações filtradas   │   │
│                      │  - Sync periódico           │   │
│  ┌───────────────┐   │  - Backup automático        │   │
│  │  AlarmManager  │──►│  - Tarefas agendadas       │   │
│  │  (exact cron)  │   └───────────────────────────┘   │
│  └───────────────┘                                    │
│                                                      │
│  ┌───────────────────────────────────────────────┐   │
│  │         Jetpack Compose UI                     │   │
│  │  Dashboard │ Matches │ Messages │ Analytics    │   │
│  │  Automations Config │ Cron Manager             │   │
│  └───────────────────────────────────────────────┘   │
└──────────────────────────────────────────────────────┘
                        │
                        ▼
               ┌─────────────────┐
               │ api.gotinder.com │
               └─────────────────┘
```

---

## Stack Técnica

| Componente         | Tecnologia               | Justificativa                                                                                       |
| ------------------ | ------------------------ | --------------------------------------------------------------------------------------------------- |
| Linguagem          | **Kotlin**               | Nativo Android, coroutines para async I/O, zero overhead de runtime extra (vs Flutter/React Native) |
| HTTP Client        | **OkHttp 4**             | O mais eficiente no Android, connection pooling, HTTP/2, interceptors nativos                       |
| Serialização       | **Kotlin Serialization** | Mais rápido que Gson/Moshi, sem reflexão em runtime                                                 |
| Banco de dados     | **Room** (SQLite)        | Compile-time query verification, integração nativa com Flow/coroutines                              |
| Async              | **Coroutines + Flow**    | Lightweight threads (~1KB vs ~1MB de Java threads), backpressure nativo                             |
| Tarefas periódicas | **WorkManager**          | Sobrevive a reboots, respeita Doze mode, constraints de rede/bateria                                |
| Tarefas exatas     | **AlarmManager (exact)** | Para cron jobs que precisam rodar em horário exato                                                  |
| UI                 | **Jetpack Compose**      | Menor footprint que Views XML, recomposição eficiente                                               |
| DI                 | **Hilt**                 | Compile-time DI, zero overhead em runtime                                                           |
| Preferências       | **DataStore**            | Substituto moderno do SharedPreferences, coroutine-native                                           |
| Gráficos/Charts    | **Vico**                 | Compose-native, leve, performático                                                                  |

---

## Estrutura do Projeto

```
com.tindermirror/
├── app/
│   ├── TinderMirrorApp.kt              # Application class + Hilt setup
│   └── MainActivity.kt                 # Single Activity (Compose)
│
├── data/
│   ├── api/
│   │   ├── TinderApi.kt                # Interface com todos os endpoints
│   │   ├── TinderInterceptor.kt        # OkHttp interceptor (headers, anti-detecção)
│   │   ├── TokenExpirationInterceptor.kt # Detecta 401 e pede novo token
│   │   └── models/                     # DTOs da API (kotlinx.serialization)
│   │       ├── MatchResponse.kt
│   │       ├── MessageResponse.kt
│   │       ├── ProfileResponse.kt
│   │       ├── RecsResponse.kt
│   │       └── UpdatesResponse.kt
│   │
│   ├── db/
│   │   ├── TinderMirrorDatabase.kt     # Room database
│   │   ├── dao/
│   │   │   ├── MatchDao.kt
│   │   │   ├── MessageDao.kt
│   │   │   ├── ProfileDao.kt
│   │   │   └── AutomationDao.kt
│   │   └── entities/
│   │       ├── MatchEntity.kt
│   │       ├── MessageEntity.kt
│   │       ├── ProfileSeenEntity.kt
│   │       ├── AutomationRuleEntity.kt
│   │       └── CronJobEntity.kt
│   │
│   ├── repository/
│   │   ├── MatchRepository.kt
│   │   ├── MessageRepository.kt
│   │   └── SyncRepository.kt
│   │
│   ├── auth/
│   │   └── TokenManager.kt             # Secure storage + validação do token
│   │
│   └── preferences/
│       └── UserPreferences.kt          # DataStore
│
├── domain/
│   ├── sync/
│   │   └── SyncEngine.kt               # Orquestra sync com a API
│   ├── automation/
│   │   ├── AutomationEngine.kt         # Avalia regras e executa ações
│   │   ├── rules/
│   │   │   ├── AutoReplyRule.kt
│   │   │   ├── NotificationFilterRule.kt
│   │   │   ├── AutoLikeRule.kt
│   │   │   └── KeywordAlertRule.kt
│   │   └── models/
│   │       ├── Rule.kt
│   │       ├── Trigger.kt
│   │       └── Action.kt
│   └── analytics/
│       └── StatsCalculator.kt          # Métricas e estatísticas
│
├── work/
│   ├── SyncWorker.kt                   # WorkManager: sync periódico
│   ├── AutomationWorker.kt            # WorkManager: executar automações
│   ├── BackupWorker.kt                # WorkManager: backup do DB
│   └── CronScheduler.kt              # Agenda/cancela jobs
│
├── ui/
│   ├── navigation/
│   │   └── NavGraph.kt
│   ├── theme/
│   │   └── Theme.kt
│   ├── screens/
│   │   ├── auth/
│   │   │   ├── TokenInputScreen.kt     # Tela para colar o token
│   │   │   └── TokenInputViewModel.kt
│   │   ├── dashboard/
│   │   │   ├── DashboardScreen.kt      # Visão geral: stats, atividade
│   │   │   └── DashboardViewModel.kt
│   │   ├── matches/
│   │   │   ├── MatchListScreen.kt
│   │   │   ├── MatchDetailScreen.kt
│   │   │   └── MatchViewModel.kt
│   │   ├── messages/
│   │   │   ├── ConversationListScreen.kt
│   │   │   ├── ChatScreen.kt
│   │   │   └── MessageViewModel.kt
│   │   ├── automation/
│   │   │   ├── AutomationListScreen.kt
│   │   │   ├── RuleEditorScreen.kt
│   │   │   └── AutomationViewModel.kt
│   │   ├── cron/
│   │   │   ├── CronManagerScreen.kt
│   │   │   └── CronViewModel.kt
│   │   ├── analytics/
│   │   │   ├── AnalyticsScreen.kt
│   │   │   └── AnalyticsViewModel.kt
│   │   └── settings/
│   │       ├── SettingsScreen.kt
│   │       └── SettingsViewModel.kt
│   └── components/
│       ├── MatchCard.kt
│       ├── MessageBubble.kt
│       ├── StatCard.kt
│       └── RuleConfigCard.kt
│
└── di/
    ├── NetworkModule.kt                # OkHttp + serialization
    ├── DatabaseModule.kt               # Room
    └── WorkModule.kt                   # WorkManager
```

---

## Implementação

### 1. Autenticação — Captura do Token via Tinder Web

O método mais seguro e sem fricção: o login acontece pelo canal oficial (browser), e você só copia o token pro app.

#### Passo a passo para capturar o token

1. Abra o Chrome no PC ou celular e acesse **https://tinder.com**
2. Faça login normalmente (SMS ou Google/Facebook)
3. Abra o **DevTools** (`F12` no PC, ou veja abaixo para celular)
4. Vá na aba **Network** → filtre por `api.gotinder.com`
5. Use o Tinder normalmente (abra matches, mensagens, etc.)
6. Clique em qualquer request que aparecer
7. Nos **Request Headers**, copie o valor de `X-Auth-Token`
8. Cole no app TinderMirror

```
╔══════════════════════════════════════════════════════╗
║  Chrome DevTools → Network → Headers                ║
║                                                     ║
║  Request Headers:                                   ║
║  ┌────────────────────────────────────────────────┐  ║
║  │ X-Auth-Token: xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxx│  ║
║  │              ▲                                 │  ║
║  │              └── COPIE ESSE VALOR              │  ║
║  └────────────────────────────────────────────────┘  ║
╚══════════════════════════════════════════════════════╝
```

#### No celular (sem PC)

Para capturar direto no Android sem precisar de computador:

1. Instale o app **Kiwi Browser** (baseado no Chromium, suporta DevTools)
2. Acesse `tinder.com` e logue
3. Abra o menu → **Developer Tools**
4. Aba Network → mesma captura do token
5. Cole no TinderMirror

> **Duração do token:** O auth token do Tinder costuma durar dias a semanas. Quando expirar, o app detecta automaticamente (HTTP 401) e pede pra você colar um novo.

#### Implementação no app

```kotlin
// data/auth/TokenManager.kt

class TokenManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: TinderApi
) {
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val securePrefs: SharedPreferences by lazy {
        EncryptedSharedPreferences.create(
            context,
            "tinder_mirror_secure",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun saveToken(token: String) {
        securePrefs.edit()
            .putString("auth_token", token.trim())
            .putLong("token_saved_at", System.currentTimeMillis())
            .apply()
    }

    fun getToken(): String? =
        securePrefs.getString("auth_token", null)

    fun getTokenAge(): Long =
        System.currentTimeMillis() - securePrefs.getLong("token_saved_at", 0)

    fun clearToken() {
        securePrefs.edit().clear().apply()
    }

    /**
     * Valida o token fazendo um GET /v2/profile.
     * Retorna true se o token ainda é válido.
     */
    suspend fun validateToken(): Boolean {
        val token = getToken() ?: return false
        return try {
            api.getProfile(token)
            true
        } catch (e: HttpException) {
            if (e.code == 401) {
                clearToken()
                false
            } else throw e
        }
    }
}
```

```kotlin
// ui/screens/auth/TokenInputScreen.kt

@Composable
fun TokenInputScreen(
    onTokenSaved: () -> Unit,
    viewModel: TokenInputViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "TinderMirror",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Cole seu X-Auth-Token do Tinder Web",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(32.dp))

        OutlinedTextField(
            value = state.token,
            onValueChange = viewModel::onTokenChanged,
            label = { Text("X-Auth-Token") },
            placeholder = { Text("xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            isError = state.error != null,
            supportingText = state.error?.let { { Text(it) } }
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = { viewModel.validateAndSave(onTokenSaved) },
            modifier = Modifier.fillMaxWidth(),
            enabled = state.token.isNotBlank() && !state.isLoading
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Text("Validar e conectar")
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Instruções resumidas
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Como obter o token:",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("1. Abra tinder.com no Chrome/Kiwi Browser")
                Text("2. Logue na sua conta")
                Text("3. Abra DevTools (F12 ou menu → Developer Tools)")
                Text("4. Aba Network → clique em qualquer request")
                Text("5. Copie o valor de X-Auth-Token")
            }
        }
    }
}

@HiltViewModel
class TokenInputViewModel @Inject constructor(
    private val tokenManager: TokenManager
) : ViewModel() {

    private val _state = MutableStateFlow(TokenInputState())
    val state = _state.asStateFlow()

    fun onTokenChanged(token: String) {
        _state.update { it.copy(token = token, error = null) }
    }

    fun validateAndSave(onSuccess: () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }

            try {
                tokenManager.saveToken(_state.value.token)
                val isValid = tokenManager.validateToken()

                if (isValid) {
                    onSuccess()
                } else {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            error = "Token inválido ou expirado. Capture um novo."
                        )
                    }
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = "Erro de conexão: ${e.message}"
                    )
                }
            }
        }
    }
}

data class TokenInputState(
    val token: String = "",
    val isLoading: Boolean = false,
    val error: String? = null
)
```

#### Detecção automática de token expirado

```kotlin
// data/api/TokenExpirationInterceptor.kt

/**
 * Interceptor que detecta 401 e notifica o usuário
 * para renovar o token via Tinder Web.
 */
class TokenExpirationInterceptor @Inject constructor(
    private val tokenManager: TokenManager,
    private val notificationHelper: NotificationHelper
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())

        if (response.code == 401) {
            tokenManager.clearToken()

            notificationHelper.show(
                title = "TinderMirror — Token expirado",
                body = "Abra o app para colar um novo token do Tinder Web.",
                channelId = "token_expired"
            )
        }

        return response
    }
}
```

### 2. Interceptor OkHttp — Headers e Anti-detecção

```kotlin
// data/api/TinderInterceptor.kt

class TinderInterceptor @Inject constructor(
    private val tokenManager: TokenManager
) : Interceptor {
    companion object {
        // Simular exatamente o app oficial
        private const val USER_AGENT = "Tinder Android Version 15.5.0"
        private const val APP_VERSION = "5360"
        private const val PLATFORM = "android"
        private const val OS_VERSION = "33"  // Android 13
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()

        val request = original.newBuilder().apply {
            header("User-Agent", USER_AGENT)
            header("X-Supported-Image-Formats", "webp")
            header("app-version", APP_VERSION)
            header("platform", PLATFORM)
            header("os-version", OS_VERSION)
            header("Content-Type", "application/json")
            tokenManager.getToken()?.let { header("X-Auth-Token", it) }
        }.build()

        // Anti-detecção: delay aleatório entre requests
        val delay = (200L..800L).random()
        Thread.sleep(delay)

        return chain.proceed(request)
    }
}
```

### 3. API Client — Endpoints Principais

```kotlin
// data/api/TinderApi.kt

class TinderApi(
    private val client: OkHttpClient,
    private val json: Json
) {
    private val baseUrl = "https://api.gotinder.com"

    // ── Matches ──

    suspend fun getMatches(
        count: Int = 60,
        pageToken: String? = null
    ): MatchResponse = get(buildString {
        append("/v2/matches?count=$count")
        pageToken?.let { append("&page_token=$it") }
    })

    suspend fun getMessages(
        matchId: String,
        count: Int = 100,
        pageToken: String? = null
    ): MessageResponse = get(buildString {
        append("/v2/matches/$matchId/messages?count=$count")
        pageToken?.let { append("&page_token=$it") }
    })

    // ── Ações ──

    suspend fun sendMessage(
        matchId: String,
        message: String
    ): JsonObject = post(
        "/user/matches/$matchId",
        buildJsonObject { put("message", message) }
    )

    suspend fun like(userId: String): JsonObject =
        post("/like/$userId", null)

    suspend fun pass(userId: String): JsonObject =
        post("/pass/$userId", null)

    suspend fun superLike(userId: String): JsonObject =
        post("/like/$userId/super", null)

    // ── Perfil e Recs ──

    suspend fun getProfile(): JsonObject =
        get("/v2/profile?include=account,user")

    suspend fun getRecs(): RecsResponse =
        get("/v2/recs/core")

    // ── Updates (polling) ──

    suspend fun getUpdates(
        lastActivityDate: String = ""
    ): UpdatesResponse = post(
        "/updates",
        buildJsonObject {
            put("last_activity_date", lastActivityDate)
        }
    )

    // ── HTTP helpers ──

    private suspend inline fun <reified T> get(path: String): T =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("$baseUrl$path")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: error("Empty")
                json.decodeFromString<T>(body)
            }
        }

    private suspend inline fun <reified T> post(
        path: String,
        payload: JsonObject?
    ): T = withContext(Dispatchers.IO) {
        val reqBody = (payload?.toString() ?: "{}")
            .toRequestBody("application/json".toMediaType())

        val request = Request.Builder()
            .url("$baseUrl$path")
            .post(reqBody)
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body?.string() ?: error("Empty")
            json.decodeFromString<T>(body)
        }
    }
}
```

### 4. Database — Room Entities e DAOs

```kotlin
// data/db/entities/MatchEntity.kt

@Entity(tableName = "matches")
data class MatchEntity(
    @PrimaryKey val matchId: String,
    val personId: String,
    val personName: String,
    val personBio: String?,
    val personBirthDate: String?,
    val personPhotos: String,         // JSON array serializado
    val createdDate: String,
    val lastActivity: String,
    val isSuperLike: Boolean = false,
    val isNew: Boolean = true,        // Flag para automações
    val capturedAt: Long = System.currentTimeMillis()
)

// data/db/entities/MessageEntity.kt

@Entity(
    tableName = "messages",
    foreignKeys = [ForeignKey(
        entity = MatchEntity::class,
        parentColumns = ["matchId"],
        childColumns = ["matchId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("matchId"), Index("sentDate")]
)
data class MessageEntity(
    @PrimaryKey val messageId: String,
    val matchId: String,
    val senderId: String,
    val message: String,
    val sentDate: String,
    val messageType: String = "text",
    val isProcessed: Boolean = false,  // Flag para automações
    val capturedAt: Long = System.currentTimeMillis()
)

// data/db/entities/CronJobEntity.kt

@Entity(tableName = "cron_jobs")
data class CronJobEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String,           // "sync", "auto_reply", "backup", "auto_like"
    val intervalMinutes: Int,
    val isEnabled: Boolean = true,
    val lastRunAt: Long? = null,
    val nextRunAt: Long? = null,
    val config: String = "{}",  // JSON com params específicos do job
    val createdAt: Long = System.currentTimeMillis()
)

// data/db/entities/AutomationRuleEntity.kt

@Entity(tableName = "automation_rules")
data class AutomationRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val triggerType: String,    // "new_match", "new_message", "keyword", "schedule"
    val triggerConfig: String,  // JSON: {"keywords": ["dev","startup"]}
    val actionType: String,     // "send_message", "notify", "like", "log"
    val actionConfig: String,   // JSON: {"template": "Oi {name}! Vi que..."}
    val isEnabled: Boolean = true,
    val priority: Int = 0,
    val executionCount: Int = 0,
    val lastTriggeredAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)
```

```kotlin
// data/db/dao/MatchDao.kt

@Dao
interface MatchDao {
    @Query("SELECT * FROM matches ORDER BY lastActivity DESC")
    fun observeAll(): Flow<List<MatchEntity>>

    @Query("SELECT * FROM matches WHERE isNew = 1")
    suspend fun getNewMatches(): List<MatchEntity>

    @Query("SELECT COUNT(*) FROM matches")
    fun observeCount(): Flow<Int>

    @Upsert
    suspend fun upsertAll(matches: List<MatchEntity>)

    @Query("UPDATE matches SET isNew = 0 WHERE matchId = :matchId")
    suspend fun markProcessed(matchId: String)
}

// data/db/dao/MessageDao.kt

@Dao
interface MessageDao {
    @Query("""
        SELECT * FROM messages
        WHERE matchId = :matchId
        ORDER BY sentDate ASC
    """)
    fun observeByMatch(matchId: String): Flow<List<MessageEntity>>

    @Query("""
        SELECT * FROM messages
        WHERE isProcessed = 0 AND senderId != :myUserId
        ORDER BY sentDate ASC
    """)
    suspend fun getUnprocessedIncoming(myUserId: String): List<MessageEntity>

    @Query("""
        SELECT m.*, ma.personName
        FROM messages m
        JOIN matches ma ON m.matchId = ma.matchId
        ORDER BY m.sentDate DESC
        LIMIT :limit
    """)
    fun observeRecent(limit: Int = 50): Flow<List<MessageWithMatch>>

    @Upsert
    suspend fun upsertAll(messages: List<MessageEntity>)

    @Query("UPDATE messages SET isProcessed = 1 WHERE messageId = :id")
    suspend fun markProcessed(id: String)

    @Query("SELECT COUNT(*) FROM messages")
    fun observeCount(): Flow<Int>
}
```

```kotlin
// data/db/TinderMirrorDatabase.kt

@Database(
    entities = [
        MatchEntity::class,
        MessageEntity::class,
        ProfileSeenEntity::class,
        AutomationRuleEntity::class,
        CronJobEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class TinderMirrorDatabase : RoomDatabase() {
    abstract fun matchDao(): MatchDao
    abstract fun messageDao(): MessageDao
    abstract fun profileDao(): ProfileDao
    abstract fun automationDao(): AutomationDao
    abstract fun cronDao(): CronDao
}
```

### 5. Sync Engine — Orquestração

```kotlin
// domain/sync/SyncEngine.kt

class SyncEngine @Inject constructor(
    private val api: TinderApi,
    private val matchDao: MatchDao,
    private val messageDao: MessageDao,
    private val preferences: UserPreferences
) {
    /**
     * Sync completo: matches + mensagens de cada match.
     * Chamado pelo WorkManager periodicamente.
     */
    suspend fun fullSync(): SyncResult {
        val startTime = System.currentTimeMillis()
        var matchesSynced = 0
        var messagesSynced = 0

        try {
            // 1. Buscar matches
            var pageToken: String? = null
            do {
                val response = api.getMatches(count = 60, pageToken = pageToken)
                val entities = response.data.matches.map { it.toEntity() }
                matchDao.upsertAll(entities)
                matchesSynced += entities.size
                pageToken = response.data.nextPageToken

                delay((500L..1500L).random())  // Rate limiting
            } while (pageToken != null)

            // 2. Buscar mensagens dos matches ativos (último mês)
            val activeMatches = matchDao.getActiveMatches(
                since = System.currentTimeMillis() - 30.days.inWholeMilliseconds
            )

            for (match in activeMatches) {
                try {
                    val msgs = api.getMessages(match.matchId, count = 100)
                    val msgEntities = msgs.data.messages.map {
                        it.toEntity(match.matchId)
                    }
                    messageDao.upsertAll(msgEntities)
                    messagesSynced += msgEntities.size

                    delay((300L..1000L).random())
                } catch (e: Exception) {
                    // Log e continua com o próximo match
                    Log.w("SyncEngine", "Erro sync mensagens ${match.matchId}", e)
                }
            }

            preferences.setLastSyncTime(System.currentTimeMillis())

            return SyncResult.Success(
                matchesSynced = matchesSynced,
                messagesSynced = messagesSynced,
                durationMs = System.currentTimeMillis() - startTime
            )
        } catch (e: Exception) {
            return SyncResult.Error(e.message ?: "Unknown error")
        }
    }

    /**
     * Sync leve: só /updates (polling incremental).
     * Mais eficiente para checks frequentes.
     */
    suspend fun incrementalSync(): SyncResult {
        val lastActivity = preferences.getLastActivityDate()

        val updates = api.getUpdates(lastActivity)

        updates.matches.forEach { match ->
            matchDao.upsertAll(listOf(match.toEntity()))
            match.messages?.let { msgs ->
                messageDao.upsertAll(msgs.map { it.toEntity(match.id) })
            }
        }

        preferences.setLastActivityDate(updates.lastActivityDate)

        return SyncResult.Success(
            matchesSynced = updates.matches.size,
            messagesSynced = updates.matches.sumOf {
                it.messages?.size ?: 0
            },
            durationMs = 0
        )
    }
}

sealed class SyncResult {
    data class Success(
        val matchesSynced: Int,
        val messagesSynced: Int,
        val durationMs: Long
    ) : SyncResult()

    data class Error(val message: String) : SyncResult()
}
```

### 6. Automation Engine — Motor de Regras

```kotlin
// domain/automation/AutomationEngine.kt

class AutomationEngine @Inject constructor(
    private val api: TinderApi,
    private val matchDao: MatchDao,
    private val messageDao: MessageDao,
    private val automationDao: AutomationDao,
    private val notificationHelper: NotificationHelper
) {
    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Avalia todas as regras ativas contra novos eventos.
     */
    suspend fun processNewEvents(myUserId: String) {
        val rules = automationDao.getEnabledRules()

        // Processar novos matches
        val newMatches = matchDao.getNewMatches()
        for (match in newMatches) {
            rules.filter { it.triggerType == "new_match" }
                .sortedByDescending { it.priority }
                .forEach { rule -> executeRule(rule, match, null) }
            matchDao.markProcessed(match.matchId)
        }

        // Processar mensagens recebidas não processadas
        val unprocessed = messageDao.getUnprocessedIncoming(myUserId)
        for (msg in unprocessed) {
            val match = matchDao.getById(msg.matchId) ?: continue
            rules.filter {
                it.triggerType in listOf("new_message", "keyword")
            }.sortedByDescending { it.priority }
                .forEach { rule -> executeRule(rule, match, msg) }
            messageDao.markProcessed(msg.messageId)
        }
    }

    private suspend fun executeRule(
        rule: AutomationRuleEntity,
        match: MatchEntity,
        message: MessageEntity?
    ) {
        // Checar trigger conditions
        if (!checkTrigger(rule, match, message)) return

        // Executar ação
        when (rule.actionType) {
            "send_message" -> {
                val config = json.decodeFromString<MessageActionConfig>(
                    rule.actionConfig
                )
                val text = config.template
                    .replace("{name}", match.personName)
                    .replace("{bio}", match.personBio ?: "")

                // Delay humano antes de responder
                delay(config.delayMs ?: (5000L..30000L).random())

                api.sendMessage(match.matchId, text)
            }

            "notify" -> {
                val config = json.decodeFromString<NotifyActionConfig>(
                    rule.actionConfig
                )
                notificationHelper.show(
                    title = config.title.replace("{name}", match.personName),
                    body = message?.message
                        ?: "Novo match com ${match.personName}",
                    matchId = match.matchId
                )
            }

            "like" -> {
                delay((2000L..5000L).random())
                // Auto-like é para o deck de recs, não para matches
            }

            "log" -> {
                Log.i("Automation",
                    "Rule '${rule.name}' triggered for ${match.personName}")
            }
        }

        // Atualizar contadores
        automationDao.incrementExecutionCount(rule.id)
    }

    private fun checkTrigger(
        rule: AutomationRuleEntity,
        match: MatchEntity,
        message: MessageEntity?
    ): Boolean {
        val config = json.parseToJsonElement(rule.triggerConfig).jsonObject

        return when (rule.triggerType) {
            "new_match" -> true

            "new_message" -> message != null

            "keyword" -> {
                val keywords = config["keywords"]?.jsonArray
                    ?.map { it.jsonPrimitive.content.lowercase() }
                    ?: return false

                val searchText = listOfNotNull(
                    match.personBio,
                    message?.message
                ).joinToString(" ").lowercase()

                keywords.any { it in searchText }
            }

            else -> false
        }
    }
}

@Serializable
data class MessageActionConfig(
    val template: String,
    val delayMs: Long? = null
)

@Serializable
data class NotifyActionConfig(
    val title: String = "TinderMirror"
)
```

### 7. WorkManager — Cron Jobs

```kotlin
// work/SyncWorker.kt

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val syncEngine: SyncEngine,
    private val automationEngine: AutomationEngine,
    private val preferences: UserPreferences
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            // Sync incremental (leve, para polling frequente)
            val syncResult = syncEngine.incrementalSync()

            if (syncResult is SyncResult.Success) {
                // Processar automações nos novos dados
                val myUserId = preferences.getMyUserId()
                automationEngine.processNewEvents(myUserId)
            }

            Result.success()
        } catch (e: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }
}

// work/CronScheduler.kt

class CronScheduler @Inject constructor(
    private val workManager: WorkManager,
    private val cronDao: CronDao
) {
    companion object {
        const val SYNC_WORK = "tinder_sync"
        const val FULL_SYNC_WORK = "tinder_full_sync"
        const val BACKUP_WORK = "tinder_backup"
        const val AUTOMATION_WORK = "tinder_automation"
    }

    /**
     * Configura todos os jobs periódicos baseados na tabela cron_jobs.
     */
    suspend fun setupAllJobs() {
        val jobs = cronDao.getEnabledJobs()
        jobs.forEach { job -> scheduleJob(job) }
    }

    fun scheduleJob(job: CronJobEntity) {
        val workName = "${job.type}_${job.id}"

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<SyncWorker>(
            repeatInterval = job.intervalMinutes.toLong(),
            repeatIntervalTimeUnit = TimeUnit.MINUTES
        )
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                WorkRequest.MIN_BACKOFF_MILLIS,
                TimeUnit.MILLISECONDS
            )
            .setInputData(workDataOf("job_type" to job.type))
            .build()

        workManager.enqueueUniquePeriodicWork(
            workName,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    /**
     * Sync rápido: polling a cada 5 min (usa /updates).
     */
    fun setupIncrementalSync(intervalMinutes: Int = 5) {
        val request = PeriodicWorkRequestBuilder<SyncWorker>(
            intervalMinutes.toLong(), TimeUnit.MINUTES
        )
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()

        workManager.enqueueUniquePeriodicWork(
            SYNC_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    /**
     * Full sync: 1x por dia (puxa tudo).
     */
    fun setupFullSync() {
        val request = PeriodicWorkRequestBuilder<FullSyncWorker>(
            1, TimeUnit.DAYS
        )
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.UNMETERED)  // Só Wi-Fi
                    .setRequiresBatteryNotLow(true)
                    .build()
            )
            .build()

        workManager.enqueueUniquePeriodicWork(
            FULL_SYNC_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    /**
     * Backup do banco: semanal.
     */
    fun setupBackup() {
        val request = PeriodicWorkRequestBuilder<BackupWorker>(
            7, TimeUnit.DAYS
        ).build()

        workManager.enqueueUniquePeriodicWork(
            BACKUP_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun cancelJob(workName: String) {
        workManager.cancelUniqueWork(workName)
    }
}
```

### 8. Dependency Injection — Hilt Modules

```kotlin
// di/NetworkModule.kt

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun provideTinderInterceptor(
        tokenManager: TokenManager
    ): TinderInterceptor = TinderInterceptor(tokenManager)

    @Provides
    @Singleton
    fun provideOkHttpClient(
        interceptor: TinderInterceptor,
        tokenExpirationInterceptor: TokenExpirationInterceptor
    ): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(interceptor)
        .addInterceptor(tokenExpirationInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .connectionPool(ConnectionPool(5, 5, TimeUnit.MINUTES))
        .build()

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Provides
    @Singleton
    fun provideTinderApi(
        client: OkHttpClient,
        json: Json
    ): TinderApi = TinderApi(client, json)
}

// di/DatabaseModule.kt

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): TinderMirrorDatabase = Room.databaseBuilder(
        context,
        TinderMirrorDatabase::class.java,
        "tinder_mirror.db"
    )
        .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
        .build()

    @Provides fun provideMatchDao(db: TinderMirrorDatabase) = db.matchDao()
    @Provides fun provideMessageDao(db: TinderMirrorDatabase) = db.messageDao()
    @Provides fun provideAutomationDao(db: TinderMirrorDatabase) = db.automationDao()
    @Provides fun provideCronDao(db: TinderMirrorDatabase) = db.cronDao()
}
```

---

## Cron Jobs Disponíveis

| Job                 | Intervalo padrão | Descrição                                                 |
| ------------------- | ---------------- | --------------------------------------------------------- |
| `incremental_sync`  | 5 min            | Polling via `/updates`, captura novos matches e mensagens |
| `full_sync`         | 24h              | Sync completo de todos os matches e mensagens (só Wi-Fi)  |
| `automation_check`  | 2 min            | Avalia regras de automação contra novos eventos           |
| `backup`            | 7 dias           | Copia o `.db` para storage externo / pasta de backup      |
| `token_check`       | 12h              | Verifica se o token ainda é válido, notifica se expirou   |
| `analytics_compute` | 6h               | Recalcula estatísticas e métricas                         |

**Configurável pelo usuário:** intervalo, horários permitidos, constraints (só Wi-Fi, bateria mínima).

---

## Automações Pré-configuradas

### Templates de regras

```json
[
    {
        "name": "Boas-vindas automático",
        "trigger": { "type": "new_match" },
        "action": {
            "type": "send_message",
            "template": "Oi {name}! Tudo bem? 😊",
            "delayMs": 15000
        }
    },
    {
        "name": "Alerta de match relevante",
        "trigger": {
            "type": "keyword",
            "keywords": ["dev", "programação", "startup", "engenharia"]
        },
        "action": {
            "type": "notify",
            "title": "Match relevante: {name}"
        }
    },
    {
        "name": "Resposta automática (ausência)",
        "trigger": { "type": "new_message" },
        "action": {
            "type": "send_message",
            "template": "Oi! To meio ocupado agora, mas já te respondo! 😄",
            "delayMs": 60000
        }
    }
]
```

---

## Anti-detecção e Segurança

### Rate limiting

```kotlin
object RateLimiter {
    private val requestTimestamps = mutableListOf<Long>()
    private const val MAX_REQUESTS_PER_MINUTE = 30
    private const val WINDOW_MS = 60_000L

    suspend fun throttle() {
        val now = System.currentTimeMillis()
        requestTimestamps.removeAll { now - it > WINDOW_MS }

        if (requestTimestamps.size >= MAX_REQUESTS_PER_MINUTE) {
            val waitTime = WINDOW_MS - (now - requestTimestamps.first())
            delay(waitTime)
        }

        requestTimestamps.add(System.currentTimeMillis())

        // Jitter humano
        delay((150L..600L).random())
    }
}
```

### Boas práticas

- **Delays entre requests**: Sempre 200-800ms, nunca burst
- **User-Agent correto**: Manter atualizado com a versão real do Tinder
- **Não fazer swipe em massa**: Limite natural de ~100 likes/dia
- **Respostas automáticas com delay**: Mínimo 5-30 segundos para simular digitação
- **Rotacionar intervalos de sync**: Não usar intervalos fixos exatos
- **Token seguro**: Armazenar no EncryptedSharedPreferences

---

## build.gradle.kts (app)

```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
}

android {
    namespace = "com.tindermirror"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.tindermirror"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }

    buildFeatures {
        compose = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
}

dependencies {
    // Core
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")

    // Compose
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.activity:activity-compose:1.9.1")
    implementation("androidx.navigation:navigation-compose:2.7.7")

    // Networking
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // Serialization
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.1")

    // Room
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // WorkManager
    implementation("androidx.work:work-runtime-ktx:2.9.1")

    // Hilt
    implementation("com.google.dagger:hilt-android:2.51.1")
    ksp("com.google.dagger:hilt-android-compiler:2.51.1")
    implementation("androidx.hilt:hilt-work:1.2.0")
    ksp("androidx.hilt:hilt-compiler:1.2.0")

    // Security
    implementation("androidx.security:security-crypto:1.1.0-alpha06")

    // DataStore
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Charts
    implementation("com.patrykandpatrick.vico:compose-m3:2.0.0-alpha.19")
}
```

---

## Setup e Primeiro Uso

1. **Clone e build** o projeto no Android Studio
2. **Instale** o APK no celular
3. No Chrome ou Kiwi Browser, acesse **tinder.com** e faça login
4. Abra **DevTools** → aba **Network** → clique em qualquer request para `api.gotinder.com`
5. Copie o valor do header **`X-Auth-Token`**
6. Abra o TinderMirror e **cole o token** na tela inicial
7. O app valida o token e começa o **sync inicial** (pode levar alguns minutos)
8. Configure as **automações** desejadas na aba de regras
9. Ajuste os **cron jobs** na aba de tarefas agendadas
10. O app roda em background via WorkManager — não precisa ficar aberto

> Quando o token expirar (geralmente após dias/semanas), o app envia uma notificação pedindo para repetir os passos 3-6.

---

## Riscos e Limitações

| Risco                           | Mitigação                                                                |
| ------------------------------- | ------------------------------------------------------------------------ |
| Ban da conta pelo Tinder        | Rate limiting, delays humanos, não abusar de automações                  |
| Token expira / invalida         | App detecta 401, notifica o usuário para colar novo token via Tinder Web |
| API do Tinder muda endpoints    | Monitorar logs de erro, atualizar DTOs                                   |
| Conflito com app oficial        | Ambos podem rodar simultâneamente sem problemas                          |
| Detecção de cliente não-oficial | Headers idênticos ao app oficial, jitter em requests                     |
| Perda de dados                  | Backup automático semanal do SQLite                                      |

---

## Complemento — Notification Listener (Tempo Real)

O polling via WorkManager tem um intervalo mínimo de ~15 minutos (limitação do Android). Para reagir a eventos **em tempo real** sem polling agressivo, usamos um `NotificationListenerService` que lê as notificações do Tinder assim que chegam.

> Não precisa de root — só a permissão de **Notification Access** que o usuário concede manualmente.

```kotlin
// service/TinderNotificationListener.kt

class TinderNotificationListener : NotificationListenerService() {

    @Inject lateinit var syncEngine: SyncEngine
    @Inject lateinit var automationEngine: AutomationEngine
    @Inject lateinit var preferences: UserPreferences

    override fun onCreate() {
        super.onCreate()
        // Hilt não injeta automaticamente em Services do sistema,
        // então usamos o EntryPoint pattern
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            NotificationListenerEntryPoint::class.java
        )
        syncEngine = entryPoint.syncEngine()
        automationEngine = entryPoint.automationEngine()
        preferences = entryPoint.preferences()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        // Filtrar só notificações do Tinder
        if (sbn.packageName != "com.tinder") return

        val notification = sbn.notification
        val extras = notification.extras

        val title = extras.getString("android.title") ?: return
        val text = extras.getCharSequence("android.text")?.toString() ?: return

        // Classificar o tipo de evento
        val event = when {
            title.contains("New Match", ignoreCase = true) ||
            title.contains("Novo Match", ignoreCase = true) ->
                TinderEvent.NewMatch(name = text)

            title.contains("sent you a message", ignoreCase = true) ||
            title.contains("enviou uma mensagem", ignoreCase = true) ->
                TinderEvent.NewMessage(from = title, preview = text)

            title.contains("Super Like", ignoreCase = true) ->
                TinderEvent.SuperLike(name = text)

            else -> TinderEvent.Unknown(title = title, text = text)
        }

        // Disparar sync incremental imediato + automações
        CoroutineScope(Dispatchers.IO).launch {
            try {
                syncEngine.incrementalSync()
                val myUserId = preferences.getMyUserId()
                automationEngine.processNewEvents(myUserId)
            } catch (e: Exception) {
                Log.e("NotificationListener", "Erro ao processar evento", e)
            }
        }

        Log.i("NotificationListener", "Evento Tinder: $event")
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        // Opcional: track de notificações lidas
    }
}

sealed class TinderEvent {
    data class NewMatch(val name: String) : TinderEvent()
    data class NewMessage(val from: String, val preview: String) : TinderEvent()
    data class SuperLike(val name: String) : TinderEvent()
    data class Unknown(val title: String, val text: String) : TinderEvent()
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface NotificationListenerEntryPoint {
    fun syncEngine(): SyncEngine
    fun automationEngine(): AutomationEngine
    fun preferences(): UserPreferences
}
```

**AndroidManifest.xml:**

```xml
<service
    android:name=".service.TinderNotificationListener"
    android:permission="android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"
    android:exported="false">
    <intent-filter>
        <action android:name="android.service.notification.NotificationListenerService" />
    </intent-filter>
</service>
```

**Solicitar permissão no app:**

```kotlin
// Na SettingsScreen ou no onboarding
fun requestNotificationAccess(context: Context) {
    val intent = Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")
    context.startActivity(intent)
}

fun isNotificationAccessEnabled(context: Context): Boolean {
    val listeners = Settings.Secure.getString(
        context.contentResolver,
        "enabled_notification_listeners"
    )
    return listeners?.contains(context.packageName) == true
}
```

Com isso, o fluxo de eventos em tempo real fica:

```
Tinder notifica → NotificationListener captura → Sync incremental → Automações executam
```

E o WorkManager continua como fallback periódico caso alguma notificação seja perdida.

---

## Navegação — Fluxo do App

```kotlin
// ui/navigation/NavGraph.kt

@Composable
fun TinderMirrorNavGraph(
    tokenManager: TokenManager,
    navController: NavHostController = rememberNavController()
) {
    val hasToken = tokenManager.getToken() != null

    NavHost(
        navController = navController,
        startDestination = if (hasToken) "dashboard" else "auth"
    ) {
        // Auth
        composable("auth") {
            TokenInputScreen(
                onTokenSaved = {
                    navController.navigate("dashboard") {
                        popUpTo("auth") { inclusive = true }
                    }
                }
            )
        }

        // Main screens
        composable("dashboard") { DashboardScreen(navController) }
        composable("matches") { MatchListScreen(navController) }
        composable("matches/{matchId}") { backStackEntry ->
            val matchId = backStackEntry.arguments?.getString("matchId") ?: return@composable
            ChatScreen(matchId = matchId, navController = navController)
        }
        composable("automation") { AutomationListScreen(navController) }
        composable("automation/edit/{ruleId}") { backStackEntry ->
            val ruleId = backStackEntry.arguments?.getString("ruleId")?.toLongOrNull()
            RuleEditorScreen(ruleId = ruleId, navController = navController)
        }
        composable("cron") { CronManagerScreen(navController) }
        composable("analytics") { AnalyticsScreen(navController) }
        composable("settings") { SettingsScreen(navController) }
    }
}
```

```
┌─────────────────────────────────────────────────┐
│                  App Launch                       │
│                                                  │
│        Token existe?                             │
│        ┌──────┴──────┐                           │
│       Não           Sim                          │
│        │             │                           │
│   ┌────▼────┐  ┌────▼──────┐                    │
│   │  Token   │  │ Dashboard │◄──────────────┐    │
│   │  Input   │  │           │               │    │
│   └────┬────┘  └──┬──┬──┬──┘               │    │
│        │          │  │  │                   │    │
│   [valida]   ┌────┘  │  └────┐              │    │
│        │     │       │       │              │    │
│        └─────►  ┌────▼──┐ ┌──▼─────────┐   │    │
│              │  │Matches│ │ Automations │   │    │
│              │  └───┬───┘ └──┬─────────┘   │    │
│              │      │        │              │    │
│              │  ┌───▼───┐ ┌──▼──────────┐  │    │
│              │  │ Chat  │ │ Rule Editor │  │    │
│              │  └───────┘ └─────────────┘  │    │
│              │                              │    │
│         ┌────▼─────┐  ┌──────────┐         │    │
│         │ Analytics │  │ Settings ├─────────┘    │
│         └──────────┘  │ (logout) │               │
│                       └──────────┘               │
│                                                  │
│   [HTTP 401] ──► Notificação ──► Token Input     │
└─────────────────────────────────────────────────┘
```

---

## Helpers — Notificações

```kotlin
// util/NotificationHelper.kt

class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val CHANNEL_MATCHES = "matches"
        const val CHANNEL_MESSAGES = "messages"
        const val CHANNEL_AUTOMATION = "automation"
        const val CHANNEL_TOKEN = "token_expired"
    }

    init {
        createChannels()
    }

    private fun createChannels() {
        val manager = context.getSystemService(NotificationManager::class.java)

        listOf(
            NotificationChannel(
                CHANNEL_MATCHES, "Matches",
                NotificationManager.IMPORTANCE_HIGH
            ),
            NotificationChannel(
                CHANNEL_MESSAGES, "Mensagens",
                NotificationManager.IMPORTANCE_HIGH
            ),
            NotificationChannel(
                CHANNEL_AUTOMATION, "Automações",
                NotificationManager.IMPORTANCE_DEFAULT
            ),
            NotificationChannel(
                CHANNEL_TOKEN, "Token expirado",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avisa quando o token do Tinder expira"
            }
        ).forEach { manager.createNotificationChannel(it) }
    }

    fun show(
        title: String,
        body: String,
        channelId: String = CHANNEL_AUTOMATION,
        matchId: String? = null
    ) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            matchId?.let { putExtra("matchId", it) }
        }

        val pendingIntent = PendingIntent.getActivity(
            context, matchId?.hashCode() ?: 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.notify(matchId?.hashCode() ?: System.currentTimeMillis().toInt(), notification)
    }
}
```

---

## AndroidManifest.xml (completo)

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="com.tindermirror">

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
    <uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />

    <application
        android:name=".app.TinderMirrorApp"
        android:allowBackup="true"
        android:icon="@mipmap/ic_launcher"
        android:label="TinderMirror"
        android:supportsRtl="true"
        android:theme="@style/Theme.TinderMirror">

        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:theme="@style/Theme.TinderMirror">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <!-- Notification Listener -->
        <service
            android:name=".service.TinderNotificationListener"
            android:permission="android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"
            android:exported="false">
            <intent-filter>
                <action android:name="android.service.notification.NotificationListenerService" />
            </intent-filter>
        </service>

        <!-- WorkManager init -->
        <provider
            android:name="androidx.startup.InitializationProvider"
            android:authorities="${applicationId}.androidx-startup"
            android:exported="false"
            tools:node="merge">
            <meta-data
                android:name="androidx.work.WorkManagerInitializer"
                android:value="androidx.startup"
                tools:node="remove" />
        </provider>

    </application>
</manifest>
```
