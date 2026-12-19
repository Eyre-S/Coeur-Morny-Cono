package cc.sukazyo.cono.morny.bot.query

import cc.sukazyo.cono.morny.MornyCoeur
import cc.sukazyo.cono.morny.bot.api.EventEnv
import cc.sukazyo.cono.morny.bot.query
import cc.sukazyo.cono.morny.bot.query.MornyQueries.{QueryListenerExceptionListener, SubqueryReportErrorUnitListener}
import cc.sukazyo.cono.morny.util.tgapi.event.EventRuntimeException
import com.pengrad.telegrambot.model.Update

import scala.collection.mutable.ListBuffer

object MornyQueries {
	
	type QueryListenerExceptionListener = (ITelegramQuery, Throwable)=>Any
	type SubqueryReportErrorUnitListener = (ITelegramQuery, ExceptedInlineQueryUnit)=>Any
	
	class QueryListenerFailed (
		ex: Throwable, val queryListener: ITelegramQuery, event: EventEnv,
		message: String
	) extends EventRuntimeException.EventAboutFailed(
		ex, message
	)(event)
	
	object QueryListenerFailed {
		def apply (ex: Throwable, queryListener: ITelegramQuery, event: EventEnv): QueryListenerFailed =
			new QueryListenerFailed(
				ex, queryListener, event,
				message = s"Unexcepted exception occurred on sub-query ${queryListener.getClass.getName}"
			)
	}
	
	class QueryListenerReportedError (
		ex: Throwable, queryListener: ITelegramQuery, event: EventEnv,
		val queryResultId: String, val queryResultName: String
	) extends QueryListenerFailed(
		ex, queryListener, event,
		s"Subquery reported an error generated result \"$queryResultId\""
	)
	
}

class MornyQueries (using MornyCoeur) {
	
	private val queryInstances = Set[ITelegramQuery](
		RawText(),
		MyInformation(),
		ShareToolTwitter(),
		ShareToolBilibili(),
		ShareToolXhs(),
		ShareToolSocialContent(),
		Eggs(),
		GenError(),
	)
	
	def query (
		onQueryListenerExceptions: QueryListenerExceptionListener,
		onSubqueryReportErrorUnit: SubqueryReportErrorUnitListener
	)(event: Update): List[InlineQueryUnit[?]] = {
		val results = ListBuffer[InlineQueryUnit[?]]()
		for (instance <- queryInstances) {
			try {
				val list = instance.query(event)
				if (list != null) list.foreach { result =>
					results += result
					result match
						case err: ExceptedInlineQueryUnit =>
							onSubqueryReportErrorUnit(instance, err)
						case _ =>
				}
			} catch case e: Throwable =>
				onQueryListenerExceptions(instance, e)
				results += ExceptedInlineQueryUnit(
					s"[core/generic-error/${instance.name}]", s"[Subquery Failed] ${instance.name}",
					Exception(s"Internal error occurred on subquery ${instance.getClass.getName}: ${e.getMessage}")
				)
		}
		results.result()
	}
	
}
