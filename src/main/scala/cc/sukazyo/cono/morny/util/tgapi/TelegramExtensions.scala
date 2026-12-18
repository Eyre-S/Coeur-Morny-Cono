package cc.sukazyo.cono.morny.util.tgapi

import cc.sukazyo.cono.morny.util.tgapi.event.EventRuntimeException
import com.pengrad.telegrambot.TelegramBot
import com.pengrad.telegrambot.model.{Message as TMessage, *}
import com.pengrad.telegrambot.request.{BaseRequest, GetChatMember}
import com.pengrad.telegrambot.response.BaseResponse

import scala.annotation.targetName
import scala.collection.mutable.ListBuffer

object TelegramExtensions {
	
	object Bot { extension (bot: TelegramBot) {
		
		@throws[EventRuntimeException]
		def exec [T <: BaseRequest[T, R], R <: BaseResponse] (request: T, onError_message: String = ""): R = {
			try {
				val response = bot `execute` request
				if response isOk then return response
				throw EventRuntimeException.ActionFailed(
					if onError_message isEmpty then response.errorCode toString else onError_message,
					response
				)
			} catch
				case e: EventRuntimeException.ActionFailed => throw e
				case e: RuntimeException =>
					throw EventRuntimeException.ClientFailed(e)
		}
		
	}}
	
	object Chat { extension (chat: Chat) {
		
		def hasMember (user: User) (using TelegramBot): Boolean =
			memberHasPermission(user, ChatMember.Status.member)
		
		def memberHasPermission (user: User, permission: ChatMember.Status) (using bot: TelegramBot): Boolean = {
			
			//noinspection ScalaUnusedSymbol
			enum UserPermissionLevel(val level: Int):
				private case CREATOR extends UserPermissionLevel(10)
				private case ADMINISTRATOR extends UserPermissionLevel(3)
				private case MEMBER extends UserPermissionLevel(1)
				private case RESTRICTED extends UserPermissionLevel(-1)
				private case LEFT extends UserPermissionLevel(-3)
				private case KICKED extends UserPermissionLevel(-5)
				@targetName("equalOrGreaterThan")
				def >= (another: UserPermissionLevel): Boolean = this.level >= another.level
			object UserPermissionLevel:
				def apply(status: ChatMember.Status): UserPermissionLevel =
					status match
						case ChatMember.Status.creator => CREATOR
						case ChatMember.Status.administrator => ADMINISTRATOR
						case ChatMember.Status.member => MEMBER
						case ChatMember.Status.restricted => RESTRICTED
						case ChatMember.Status.left => LEFT
						case ChatMember.Status.kicked => KICKED
				def apply (chatMember: ChatMember): UserPermissionLevel = apply(chatMember.status)
			
			import Bot.*
			val chatMember: ChatMember = (bot `exec` GetChatMember(chat.id, user.id)).chatMember
			if chatMember eq null then false
			else UserPermissionLevel(chatMember) >= UserPermissionLevel(permission)
			
		}
		
	}}
	
	object Message {
		
		/** [[MessageEntity]], and its related text.
		  *
		  * For example. `link is: <a href="example.com">link</a>~` have an entity of { type=[[MessageEntity.Type.text_link text_link]],
		  * url="example.com" }, and the related text of that entity is `"link"`.
		  */
		type EntityAndText = (entity: MessageEntity, text: String)
		
		extension (self: TMessage) {
			
			/** Get the showing text of this [[TMessage]].
			  *
			  * If [[TMessage.text()]] exists (non-null), then its returned. Or else, it will fallback to
			  * [[TMessage.caption() Message.caption()]] for media message capability. If no text in anywhere, an empty
			  * `""` is returned.
			  *
			  * It never returns [[null]], so its null-safe related to native API.
			  */
			def textSafe: String = {
				if self.text != null then
					self.text
				else if self.caption != null then
					self.caption
				else ""
			}
			
			/** Get the [[MessageEntity message entities]] of [[textSafe showing text]].
			  *
			  * - Return [[TMessage.entities]] if [[textSafe]] returns [[TMessage.text]]
			  * - Return [[TMessage.captionEntities]] if [[textSafe]] returns [[TMessage.caption]]
			  *
			  * If the [[textSafe]] does not contain/relate to any message entities, or no text is provided, an [[Nil empty
			  * array]] is provided.
			  *
			  * This method will convert API's java [[Array]] to scala [[List]].
			  *
			  * It never returns [[null]], so its null-safe related to native API.
			  */
			def entitiesSafe: List[MessageEntity] = {
				if self.text != null then
					if self.entities != null then self.entities.toList else Nil
				else if self.caption != null then
					if self.captionEntities != null then self.captionEntities.toList else Nil
				else Nil
			}
			
			/** For one specific [[MessageEntity.Type message entity type]], scan and list all the entities with that
			  * type, along with the related text of the entity.
			  *
			  * ## What it does
			  *
			  * For example, message "@user1 and @user2" have two *mention* entity. Use this method on it, will get:
			  *
			  * - MessageEntity_1 -> "@user1"
			  * - MessageEntity_2 -> "@user2"
			  *
			  * returned.
			  *
			  * This method is designed for finding out who is mentioned, or what links is provided in a long message.
			  *
			  * ## Capability
			  *
			  * It uses [[textSafe]] and [[entitiesSafe]] underlying. So its compatible with media messages.
			  *
			  * It's not compatible with cases that both [[TMessage.text]] and [[TMessage.caption]] exists. Only one of
			  * them (it will be *text*) is processed.
			  * 
			  * @param entityType [[MessageEntity.Type Type of entity]], only entities match this entity will show in
			  *                   result.
			  * @return List of [[EntityAndText]] tuple. Ordered in the original entity list order.
			  */
			def getRelatedTextsOf (entityType: MessageEntity.Type): List[EntityAndText] = {
				val buffer = ListBuffer[EntityAndText]()
				val entities = self.entitiesSafe
				val text = self.textSafe
				for (entity <- entities) if (entity.`type` == entityType) {
					//noinspection ScalaUnnecessaryParentheses
					buffer += ((
						entity,
						text.substring(entity.offset, entity.offset + entity.length)
					))
				}
				buffer.toList
			}
			
		}
	}
	
	object Update { extension (self: Update) {
		
		def tryGetGroupId: Option[String] =
			if self.message != null then
				Option(self.message.mediaGroupId)
			else None
		
	}}
	
	class LimboUser (id: Long) extends User(id)
	class LimboChat (val _id: Long) extends Chat() {
		override val id: java.lang.Long = _id
	}
	class LimboMessage (
		override val text: String = null,
		override val entities: Array[MessageEntity] = null,
		override val caption: String = null,
		override val captionEntities: Array[MessageEntity] = null
	) extends TMessage
	
}
