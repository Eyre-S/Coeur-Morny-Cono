package cc.sukazyo.cono.morny.test.utils.tgapi

import cc.sukazyo.cono.morny.test.MornyTests
import cc.sukazyo.cono.morny.util.tgapi.TelegramExtensions.LimboMessage
import cc.sukazyo.cono.morny.util.tgapi.TelegramExtensions.Message.{entitiesSafe, getRelatedTextsOf, textSafe}
import com.pengrad.telegrambot.model.MessageEntity
import com.pengrad.telegrambot.model.MessageEntity.Type.*
import org.scalatest.Inspectors
import org.scalatest.prop.TableDrivenPropertyChecks

class TelegramExtensionsMessageTest extends MornyTests with TableDrivenPropertyChecks with Inspectors {
	
	private def e (ty: MessageEntity.Type, offset: Int, length: Int): MessageEntity =
		new MessageEntity(ty, offset, length)
	
	private def entities (es: MessageEntity*): Array[MessageEntity] =
		es.toArray
	
	"A message" - {
		
		"can get text safely" - {
			
			"should be non-null with empty string even without any texts" in {
				LimboMessage().textSafe should not be null
				LimboMessage().textSafe shouldBe ""
			}
			
			"should use text as primary message" in {
				LimboMessage(text = "text").textSafe shouldEqual "text"
				LimboMessage(text = "text", caption = "MessageCaption").textSafe shouldEqual "text"
			}
			
			"should use caption as text fallback" in {
				LimboMessage(caption = "MessageCaption").textSafe shouldEqual "MessageCaption"
			}
			
		}
		
		"can get text entity safely" - {
			
			"should be non-null with empty list even without any entities" in {
				LimboMessage().entitiesSafe should not be null
				LimboMessage().entitiesSafe shouldBe Nil
				LimboMessage(text = "text").entitiesSafe shouldBe Nil
				LimboMessage(caption = "...", captionEntities = Array()).entitiesSafe shouldBe Nil
			}
			
			"should use text entity as primary message" in {
				LimboMessage(text = "text", entities = entities(e(bold, 0, 4)))
					.entitiesSafe shouldEqual List(e(bold, 0, 4))
				LimboMessage(
					text = "text", entities = entities(e(bold, 0, 4)),
					caption = "MessageCaption", captionEntities = entities(e(italic, 0, 7))
				).entitiesSafe shouldEqual List(e(bold, 0, 4))
			}
			
			"should use caption as text fallback" in {
				LimboMessage(caption = "MessageCaption", captionEntities = entities(e(italic, 0, 7)))
					.entitiesSafe shouldEqual List(e(italic, 0, 7))
			}
			
			"should not" - {
				
				"return entities that not match textSafe" in {
					
					LimboMessage(
						text = null, entities = entities(e(bold, 0, 4)),
						caption = "MessageCaption", captionEntities = entities(e(italic, 0, 7))
					).entitiesSafe shouldEqual List(e(italic, 0, 7))
					
					LimboMessage(
						text = "text", entities = null,
						caption = "MessageCaption", captionEntities = entities(e(italic, 0, 7))
					).entitiesSafe shouldEqual Nil
					
				}
				
			}
			
		}
		
		"can get (entity, relatedText) list of given MessageEntity type" - {
			
			"should be null-safety" in {
				LimboMessage().getRelatedTextsOf(underline) should not be null
				LimboMessage(text = "hello~", entities = entities(e(bold, 0, 1)))
					.getRelatedTextsOf(url) should not be null
			}
			
			"should get all related entries" in {
				val entries = LimboMessage(
					text = "a b c",
					entities = entities(e(underline, 0, 1), e(underline, 2, 1), e(underline, 4, 1))
				).getRelatedTextsOf(underline)
				entries should have size 3
				forExactly(1, entries) { _.text shouldEqual "a" }
				forExactly(1, entries) { _.text shouldEqual "b" }
				forExactly(1, entries) { _.text shouldEqual "c" }
			}
			
			"should filtered non-related entries" in {
				val entries = LimboMessage(
					text = "a b c",
					entities = entities(e(underline, 0, 1), e(bold, 2, 1), e(underline, 4, 1))
				).getRelatedTextsOf(MessageEntity.Type.underline)
				entries should have size 2
				forExactly(1, entries) { _.text shouldEqual "a" }
				forExactly(1, entries) { _.text shouldEqual "c" }
			}
			
			"should have and only have related text given" in {
				LimboMessage(
					text = "see Example Website and @morny_bot, ok?",
					entities = entities(e(text_link, 4, 15).url("https://example.com"), e(mention, 24, 10))
				).getRelatedTextsOf(text_link).head.text shouldEqual "Example Website"
			}
			
			"should be caption compatible" in {
				LimboMessage(
					caption = "see Example Website and @morny_bot, ok?",
					captionEntities = entities(e(text_link, 4, 15).url("https://example.com"), e(mention, 24, 10))
				).getRelatedTextsOf(text_link).head.text shouldEqual "Example Website"
			}
			
			"should be CJK compatible" in {
				LimboMessage(
					text = "你看！今天的月亮是圓的",
					entities = entities(e(text_link, 6, 2).url("https://wiki.ori/Moon"))
				).getRelatedTextsOf(text_link).head.text shouldEqual "月亮"
			}
			
			"should be emoji compatible" in {
				LimboMessage(
					text = "你看\uD83D\uDC40！今天的\uD83C\uDF15月亮是圓的",
					entities = entities(e(text_link, 10, 2).url("https://wiki.ori/Moon"))
				).getRelatedTextsOf(text_link).head.text shouldEqual "月亮"
			}
			
			"should have entity context preserved" in {
				val message = LimboMessage(
					text = "一个 @bot_father_bot 的消息，和一个链接。",
					entities = entities(e(mention, 3, 15), e(text_link, 26, 2).url("https://example.com/"))
				).getRelatedTextsOf(text_link).head.entity.url shouldEqual "https://example.com/"
			}
			
		}
		
	}
	
}
