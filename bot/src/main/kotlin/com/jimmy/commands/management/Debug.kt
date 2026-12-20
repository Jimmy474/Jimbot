package com.jimmy.commands.management

import com.jimmy.annotations.AutoDefer
import com.jimmy.annotations.SlashCommand
import com.jimmy.commands.SlashCommandContext
import com.jimmy.database.DatabaseFactory
import com.zaxxer.hikari.HikariDataSource
import dev.kord.core.Kord
import dev.kord.core.behavior.interaction.response.edit
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.interaction.response.PublicMessageInteractionResponse
import dev.kord.rest.builder.message.embed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.count
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import java.lang.management.ManagementFactory
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.DurationUnit
import kotlin.time.TimeSource
import kotlin.time.measureTime

@AutoDefer
@SlashCommand
class Debug : BaseManagementCommand() {
    override val description: String = "Debugging commands"

    override suspend fun execute(context: SlashCommandContext) {
        val def = context.deferredPublic ?: return
        val kord: Kord = context.event.kord

        (val dispatchToIoDuration, val postQueryDuration, val connectionAcquireDuration, val queryExecDuration, val commitAndCloseDuration, val totalDuration, val activeConnections, val idleConnections, val threadsAwaitingConnection) = measureDetailedDbLatency(DatabaseFactory.dataSource)

        val gatewayPing = kord.gateway.averagePing?.toDouble(DurationUnit.MILLISECONDS)?.let { "%.2f ms".format(it) } ?: "N/A"

        val runtime = Runtime.getRuntime()
        val usedMemMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024)
        val maxMemMb = runtime.maxMemory() / (1024 * 1024)
        val uptime = ManagementFactory.getRuntimeMXBean().uptime.milliseconds
        val threadCount = ManagementFactory.getThreadMXBean().threadCount

        var resp: PublicMessageInteractionResponse
        val restDuration = measureTime {
            resp = def.respond {
                content = "Running diagnostics..."
            }
        }

        resp.edit {
            content = ""
            embed {
                title = "Bot Diagnostics"
                field("Database Latency", inline = true) {
                    """
                    **Dispatch To Io Duration:** ${dispatchToIoDuration.formatMs()}
                    **Connection Acquire Duration:** ${connectionAcquireDuration.formatMs()}
                    **Query Exec Duration:** ${queryExecDuration.formatMs()}
                    **Commit And Close Duration:** ${commitAndCloseDuration.formatMs()}
                    **Total Duration:** ${totalDuration.formatMs()}
                    **Active Connections:** $activeConnections
                    **Idle Connections:** $idleConnections
                    **Threads Awaiting Connection:** $threadsAwaitingConnection
					**Post Query Duration:** ${postQueryDuration.formatMs()}
                    """.trimIndent()
                }
                field("Discord Latency", inline = true) {
                    """
                    **Gateway:** $gatewayPing
                    **REST API:** ${restDuration.formatMs()}
                    """.trimIndent()
                }
                field("System & JVM", inline = false) {
                    """
                    **Memory:** ${usedMemMb}MB / ${maxMemMb}MB
                    **Uptime:** ${uptime.toComponents { d, h, m, s, _ -> "${d}d ${h}h ${m}m ${s}s" }}
                    **Threads:** $threadCount
                    **Guilds (Cached):** ${kord.guilds.count()}
                    """.trimIndent()
                }
            }
        }
    }

    private fun Duration.formatMs(): String =
        "%.2f ms".format(this.toDouble(DurationUnit.MILLISECONDS))

    suspend fun measureDetailedDbLatency(dataSource: HikariDataSource): DetailedDbDiagnostics {
        var dispatchDuration = Duration.ZERO
        var acquireDuration = Duration.ZERO
        var queryDuration = Duration.ZERO
        var postQueryDuration = Duration.ZERO

        val startMark = TimeSource.Monotonic.markNow()

        withContext(Dispatchers.IO) {
            suspendTransaction(readOnly = true) {
                dispatchDuration = startMark.elapsedNow()

                acquireDuration = measureTime {
                    connection.connection
                }

                queryDuration = measureTime {
                    exec("SELECT 1") { rs -> rs.next() }
                }

                val afterQueryMark = TimeSource.Monotonic.markNow()
                postQueryDuration = afterQueryMark.elapsedNow()
            }
        }

        val totalDuration = startMark.elapsedNow()
        val poolStats = dataSource.hikariPoolMXBean

        return DetailedDbDiagnostics(
            dispatchToIoDuration = dispatchDuration,
            connectionAcquireDuration = acquireDuration,
            queryExecDuration = queryDuration,
            commitAndCloseDuration = totalDuration - (dispatchDuration + acquireDuration + queryDuration),
            totalDuration = totalDuration,
            activeConnections = poolStats.activeConnections,
            idleConnections = poolStats.idleConnections,
            threadsAwaitingConnection = poolStats.threadsAwaitingConnection,
			postQueryDuration = postQueryDuration
        )
    }

}

data class DetailedDbDiagnostics(
    val dispatchToIoDuration: Duration,
    val connectionAcquireDuration: Duration,
    val queryExecDuration: Duration,
    val commitAndCloseDuration: Duration,
    val totalDuration: Duration,
    val activeConnections: Int,
    val idleConnections: Int,
    val threadsAwaitingConnection: Int,
	val postQueryDuration: Duration
)
