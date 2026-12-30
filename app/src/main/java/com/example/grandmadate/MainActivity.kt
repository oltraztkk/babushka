)
                GlanceSpacer(modifier = GlanceModifier.glanceHeight(4.dp))
                GlanceText(
                    text = dayOfWeek,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFFFFFFF)),
                        fontSize = 28.sp,
                        fontWeight = GlanceFontWeight.Bold,
                        textAlign = GlanceTextAlign.Center
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

class DateWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DateWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        MidnightUpdateScheduler.scheduleNextMidnight(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        MidnightUpdateScheduler.scheduleNextMidnight(context)
    }
}

class DateWidgetWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        DateWidget().updateAll(applicationContext)
        MidnightUpdateScheduler.scheduleNextMidnight(applicationContext)
        return Result.success()
    }
}

object MidnightUpdateScheduler {

    private const val UNIQUE_WORK_NAME = "grandma_date_midnight_update"

    fun scheduleNextMidnight(context: Context) {
        val now = LocalDateTime.now()
        val nextRun = now.toLocalDate().plusDays(1).atTime(0, 5)
        val delay = Duration.between(now, nextRun).coerceAtLeast(Duration.ofMinutes(1))

        val request = OneTimeWorkRequestBuilder<DateWidgetWorker>()
            .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MidnightUpdateScheduler.scheduleNextMidnight(this)

        setContent {
            val scope = rememberCoroutineScope()
            var status by remember { mutableStateOf("Виджет готов к добавлению на экран") }
            val (dayMonth, dayOfWeek) = formatTodayRu()

            LaunchedEffect(Unit) {
                DateWidget().updateAll(applicationContext)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                ComposeText(
                    text = "$dayMonth\n$dayOfWeek",
                    color = Color(0xFFFFEB3B),
                    fontSize = 36.sp,
                    lineHeight = 44.sp,
                    fontWeight = ComposeFontWeight.Bold,
                    textAlign = ComposeTextAlign.Center
                )
                Spacer(modifier = Modifier.height(32.dp))
                Button(onClick = {
                    scope.launch {
                        DateWidget().updateAll(applicationContext)
                        MidnightUpdateScheduler.scheduleNextMidnight(applicationContext)
                        status = "Дата обновлена"
                    }
                }) {
                    ComposeText("Обновить виджет сейчас", fontSize = 18.sp)
                }
                Spacer(modifier = Modifier.height(12.dp))
                ComposeText(
                    text = status,
                    color = Color.White,
                    fontSize = 16.sp,
                    textAlign = ComposeTextAlign.Center
                )
            }
        }
    }
}
