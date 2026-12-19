package cc.sukazyo.cono.morny.bot.query

import com.pengrad.telegrambot.model.Update

class GenError extends ITelegramQuery {
	
	val name = "Testing.GenError"
	
	override def query (event: Update): List[InlineQueryUnit[?]] | Null = {
		
		event.inlineQuery.query match {
			case "!!!gen-err" =>
				throw RuntimeException("Test exception!")
			case "!!!gen-new-err" =>
				List(ExceptedInlineQueryUnit(
					"[query/error/new-form]",
					"Test error!",
					RuntimeException("Test exception!")
				))
			case _ => null
		}
		
	}
	
}
