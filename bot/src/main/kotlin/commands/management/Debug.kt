package com.jimmy.commands.management

import com.jimmy.annotations.AutoDefer
import com.jimmy.annotations.SlashCommand
import com.jimmy.commands.SlashCommandContext
import dev.kord.core.Kord
import dev.kord.core.behavior.interaction.response.edit
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.interaction.response.PublicMessageInteractionResponse
import dev.kord.rest.builder.message.embed
import kotlinx.coroutines.flow.count
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import java.lang.management.ManagementFactory
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.DurationUnit
import kotlin.time.measureTime

@AutoDefer
@SlashCommand
class Debug : BaseManagementCommand() {
    override val description: String = "Debugging commands"

    override suspend fun execute(context: SlashCommandContext) {
        val def = context.deferredPublic ?: return
        val kord: Kord = context.event.kord

        (val totalDuration, val queryOnlyDuration, val poolWaitDuration) = measureDetailedDbLatency()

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
                    **Total:** ${totalDuration.formatMs()}
                    **Query:** ${queryOnlyDuration.formatMs()}
                    **Pool Wait:** ${poolWaitDuration.formatMs()}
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

    suspend fun measureDetailedDbLatency(): DbLatencyMetrics {
        var queryDuration = Duration.ZERO

        val totalDuration = measureTime {
            suspendTransaction {
                queryDuration = measureTime {
                    exec("SELECT 1") { rs -> rs.next() }
                }
            }
        }

        return DbLatencyMetrics(
            totalDuration = totalDuration,
            queryOnlyDuration = queryDuration,
            poolWaitDuration = totalDuration - queryDuration
        )
    }
}

data class DbLatencyMetrics(
    val totalDuration: Duration,
    val queryOnlyDuration: Duration,
    val poolWaitDuration: Duration
)
