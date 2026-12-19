package cc.sukazyo.cono.morny.bot.query

import com.pengrad.telegrambot.model.request.{InlineQueryResultArticle, InputTextMessageContent, ParseMode}

class ExceptedInlineQueryUnit (val id: String, val name: String, val exception: Exception)
	extends InlineQueryUnit[InlineQueryResultArticle] (
		result =
			InlineQueryResultArticle(id, s"[Error] $name", InputTextMessageContent(
				// language=html
				s"""<b>▌Inline Result Generate Error</b>
				   |
				   |Query id: <code>$id</code>
				   |Query name: <code>$name</code>
				   |
				   |Exception summary:
				   |<pre><code class="language-log">${exception.getMessage}</code></pre>
				   |
				   |You can report this to my master for support."""
					.stripMargin
			).parseMode(ParseMode.HTML)).description(s"${exception.getClass.getSimpleName}: ${exception.getMessage}")
	) {
	
	this.cacheTime = 0
	this.isPersonal = true
	
}
