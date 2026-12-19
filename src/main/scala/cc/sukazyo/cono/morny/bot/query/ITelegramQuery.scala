package cc.sukazyo.cono.morny.bot.query

import com.pengrad.telegrambot.model.Update

trait ITelegramQuery {
	
	/** Name of this query.
	  *
	  * Will only be used when [[query this query]] occurs exceptions. This name will be displayed for user to know
	  * where have problems.
	  */
	def name: String
	
	/** Will be call when an [[Update.inlineQuery]] is emitted.
	  * 
	  * All the registerd [[ITelegramQuery]] will be emitted. Any of the returned [[InlineQueryUnit]] from any [[ITelegramQuery]]
	  * will be merged into one large [[InlineQueryResult]] list and return to Telegram API.
	  * 
	  * If this method happens an [[java.lang.Exception]], an [[InlineQueryUnit]] with [[name]] and exception details
	  * will be automatically generated in [[MornyQueries manager]]. It does not affect other [[ITelegramQuery]]'s run.
	  * 
	  * If no query result should be returned to user, return [[Nil]] (recommended) or `null` (old, not recommended).
	  */
	def query (event: Update): List[InlineQueryUnit[?]] | Null
	
}
