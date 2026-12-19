package com.example

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.entity.CharacterEntity
import com.example.data.repository.CharacterSerializer
import com.example.data.repository.GitHubBoxRepository
import com.example.data.repository.StoreRepository
import com.example.util.ImageStorageHelper
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GitHubBoxAndSerializerTest {

    private fun createTempPngUri(dir: File, name: String): Uri {
        val bmp = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        val file = File(dir, "$name.png")
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return Uri.fromFile(file)
    }

    private fun createTempJpegUri(dir: File, name: String): Uri {
        val bmp = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        val file = File(dir, "$name.jpg")
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        return Uri.fromFile(file)
    }

    @Test
    fun `exportToJson converts file uris for avatar banners frame and references into Base64`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tempDir = File(context.cacheDir, "serializer_test_${System.currentTimeMillis()}").apply { mkdirs() }
        try {
            val avatarUri = createTempPngUri(tempDir, "avatar").toString()
            val bannerUri = createTempJpegUri(tempDir, "banner").toString()
            val greetingBannerUri = createTempJpegUri(tempDir, "greeting_banner").toString()
            val frameUri = createTempPngUri(tempDir, "frame").toString()
            val refUri = createTempJpegUri(tempDir, "ref").toString()

            val character = CharacterEntity(
                name = "ЖужаТест",
                avatarUri = avatarUri,
                bannerUri = bannerUri,
                greetingBannerUri = greetingBannerUri,
                avatarFrameUri = frameUri,
                referenceImages = JSONArray().put(refUri).toString(),
                shortDescription = "Пушистый шершень",
                appearance = "Жёлтая шерсть",
                personality = "Игривый",
                greetingMessage = "Привет!",
                habits = "Шевелит усиками",
                likes = "Мёд",
                dislikes = "Шум",
                age = 19,
                birthDate = "",
                knowledgeCards = JSONArray().put(JSONObject().apply {
                    put("title", "жужа")
                    put("content", "лор")
                    put("isImportant", true)
                }).toString(),
                tags = JSONArray().put("шершень").toString(),
                voiceStyle = "Дерзкий и ироничный",
                isAdult = true,
                communicationFormality = "informal_ty",
                startingRelationship = "friends",
                author = "bad_kn1fe"
            )

            val jsonStr = CharacterSerializer.exportToJson(character, context)
            val root = JSONObject(jsonStr)
            assertEquals("untitled_ai_character_card", root.getString("spec"))
            val data = root.getJSONObject("data")

            val exportedAvatar = data.getString("avatar_uri")
            val exportedBanner = data.getString("banner_uri")
            val exportedGreetingBanner = data.getString("greeting_banner_uri")
            val exportedFrame = data.getString("avatar_frame")
            val exportedFrameB64 = data.getString("avatar_frame_base64")
            val exportedRefs = data.getJSONArray("reference_images")

            assertTrue(exportedAvatar.startsWith("data:image/png;base64,"))
            assertTrue(exportedBanner.startsWith("data:image/jpeg;base64,"))
            assertTrue(exportedGreetingBanner.startsWith("data:image/jpeg;base64,"))
            assertTrue(exportedFrame.startsWith("data:image/png;base64,"))
            assertEquals(exportedFrame, exportedFrameB64)
            assertEquals(1, exportedRefs.length())
            assertTrue(exportedRefs.getString(0).startsWith("data:image/jpeg;base64,"))

            assertFalse(exportedAvatar.contains("file://"))
            assertFalse(exportedBanner.contains("file://"))
            assertFalse(exportedGreetingBanner.contains("file://"))
            assertFalse(exportedRefs.getString(0).contains("file://"))

            assertTrue(ImageStorageHelper.isBase64Image(exportedAvatar))
            assertTrue(ImageStorageHelper.isBase64Image(exportedBanner))
            assertTrue(ImageStorageHelper.isBase64Image(exportedFrame))

            val reimported = CharacterSerializer.importFromJson(jsonStr, context).getOrThrow()
            assertEquals("ЖужаТест", reimported.name)
            assertEquals("bad_kn1fe", reimported.author)
            assertEquals("informal_ty", reimported.communicationFormality)
            assertEquals("friends", reimported.startingRelationship)
            assertTrue(reimported.avatarUri.startsWith("file://"))
            assertTrue(reimported.bannerUri.startsWith("file://"))
            assertTrue(reimported.avatarFrameUri.startsWith("file://"))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `insertCharacterIntoBoxJson appends character preserving existing ones and updates count`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val existingBoxJson = """
            {
              "info": {
                "ver": "1.0.0",
                "character_number": "1"
              },
              "characters_list": [
                {
                  "spec": "untitled_ai_character_card",
                  "spec_version": "1.0",
                  "data": {
                    "name": "жужа",
                    "avatar_uri": "data:image/png;base64,AAAA",
                    "short_description": "Пушистый шершень",
                    "appearance": "Шерсть",
                    "personality": "Игривый",
                    "greeting_message": "О.",
                    "habits": "",
                    "likes": "Мёд",
                    "dislikes": "Дождь",
                    "age": 19,
                    "birth_date": "",
                    "knowledge_cards": [],
                    "reference_images": [],
                    "tags": [],
                    "voice_style": "Дерзкий и ироничный",
                    "is_adult": true,
                    "by": "UntitledAI"
                  }
                }
              ]
            }
        """.trimIndent()

        val newCharacter = CharacterEntity(
            name = "Акира",
            avatarUri = "data:image/png;base64,BBBB",
            bannerUri = "data:image/jpeg;base64,CCCC",
            avatarFrameUri = "data:image/png;base64,DDDD",
            shortDescription = "Новый персонаж",
            greetingMessage = "Привет!",
            age = 20,
            author = "bad_kn1fe"
        )
        val newCard = CharacterSerializer.exportToJsonObject(newCharacter, context)

        val insertResult = GitHubBoxRepository.insertCharacterIntoBoxJson(existingBoxJson, newCard)
        assertTrue(insertResult.isSuccess)
        val (updatedJson, totalCount) = insertResult.getOrThrow()
        assertEquals(2, totalCount)

        val parsedRoot = JSONObject(updatedJson)
        assertEquals("1.0.0", parsedRoot.getJSONObject("info").getString("ver"))
        assertEquals("2", parsedRoot.getJSONObject("info").getString("character_number"))
        val list = parsedRoot.getJSONArray("characters_list")
        assertEquals(2, list.length())
        assertEquals("жужа", list.getJSONObject(0).getJSONObject("data").getString("name"))
        assertEquals("Акира", list.getJSONObject(1).getJSONObject("data").getString("name"))
        assertEquals("data:image/jpeg;base64,CCCC", list.getJSONObject(1).getJSONObject("data").getString("banner_uri"))
        assertEquals("data:image/png;base64,DDDD", list.getJSONObject(1).getJSONObject("data").getString("avatar_frame"))

        // Verify StoreRepository parses the multi-character catalog intact
        val storeRepo = StoreRepository(context)
        val catalog = storeRepo.parseCatalog(updatedJson)
        assertEquals("2", catalog.info.characterNumber)
        assertEquals(2, catalog.characters.size)
        assertEquals("жужа", catalog.characters[0].name)
        assertEquals("Акира", catalog.characters[1].name)
        assertEquals("data:image/jpeg;base64,CCCC", catalog.characters[1].bannerUri)
        assertEquals("data:image/png;base64,DDDD", catalog.characters[1].avatarFrameUri)
    }

    @Test
    fun `insertCharacterIntoBoxJson fails safely on corrupted existing json`() {
        val corrupted = "{ \"info\": { \"ver\": \"1.0.0\" }, \"characters_list\": [ broken"
        val card = JSONObject().put("spec", "untitled_ai_character_card")
        val res = GitHubBoxRepository.insertCharacterIntoBoxJson(corrupted, card)
        assertTrue(res.isFailure)
    }

    @Test
    fun `parseCatalog and insertCharacterIntoBoxJson recover broken box with unclosed card missing EOF brackets and nested lore`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val brokenBoxJson = """
            {
              "info": {
                "ver": "1.0.0",
                "character_number": "2"
              },
              "characters_list": [
                {
                  "spec": "untitled_ai_character_card",
                  "spec_version": "1.0",
                  "data": {
                    "name": "жужа",
                    "avatar_uri": "data:image/png;base64,AAAA",
                    "short_description": "Пушистый шершень {не трогать скобки}",
                    "personality": "Игривый",
                    "greeting_message": "О.",
                    "age": 19,
                    "by": "UntitledAI"
                  },
                {
                  "spec": "untitled_ai_character_card",
                  "spec_version": "1.0",
                  "data": {
                    "name": "bad_kn1fe",
                    "avatar_uri": "data:image/png;base64,BBBB",
                    "banner_uri": "data:image/jpeg;base64,BANNER",
                    "greeting_banner_uri": "data:image/jpeg;base64,GREETING",
                    "avatar_frame": "data:image/png;base64,FRAME",
                    "short_description": "Тестовый с новыми фичами",
                    "personality": "Спокойный",
                    "greeting_message": "Здарова",
                    "knowledge_cards": [
                      {
                        "title": "Секрет",
                        "content": "Важный лор",
                        "isImportant": true
                      },
                      {
                        "title": "Обычное",
                        "content": "Проходная деталь",
                        "isImportant": false
                      },
                      {
                        "title": "Алиас",
                        "content": "Важно через snake_case",
                        "is_important": true
                      }
                    ],
                    "relationship_board": {
                      "nodes": [
                        { "id": "n1", "name": "Пользователь", "relationType": "Друг" }
                      ],
                      "edges": [
                        { "from": "main", "to": "n1" }
                      ],
                      "hasMainNode": true
                    },
                    "initial_relationship_title": "Доверие",
                    "initial_relationship_percent": 65,
                    "by": "bad_kn1fe"
                  }
                }
        """.trimIndent() // Intentionally missing outer } on card 1 AND missing ] } at EOF!

        val storeRepo = StoreRepository(context)
        val catalog = storeRepo.parseCatalog(brokenBoxJson)
        assertEquals(2, catalog.characters.size)
        assertEquals("жужа", catalog.characters[0].name)

        val second = catalog.characters[1]
        assertEquals("bad_kn1fe", second.name)
        assertEquals("data:image/jpeg;base64,BANNER", second.bannerUri)
        assertEquals("data:image/jpeg;base64,GREETING", second.greetingBannerUri)
        assertEquals("data:image/png;base64,FRAME", second.avatarFrameUri)
        assertEquals("Доверие (65%)", second.formatStartingRelationship(isEn = false))

        val loreCards = second.parsedKnowledgeCardItems()
        assertEquals(3, loreCards.size)
        assertTrue(loreCards[0].isImportant)
        assertFalse(loreCards[1].isImportant)
        assertTrue(loreCards[2].isImportant)

        val board = second.parsedRelationshipBoardSummary()
        assertNotNull(board)
        assertEquals(1, board!!.nodeCount)
        assertEquals(1, board.edgeCount)
        assertEquals(listOf("Пользователь (Друг)"), board.previewNames)

        // Verify publishing a 3rd card repairs the broken box.json cleanly and appends the 3rd bot
        val thirdChar = CharacterEntity(
            name = "Третий",
            avatarUri = "data:image/png;base64,CCCC",
            greetingMessage = "Хай",
            author = "bad_kn1fe"
        )
        val thirdCard = CharacterSerializer.exportToJsonObject(thirdChar, context)
        val insertRes = GitHubBoxRepository.insertCharacterIntoBoxJson(brokenBoxJson, thirdCard)
        assertTrue("Expected repair + insert to succeed, got: ${insertRes.exceptionOrNull()}", insertRes.isSuccess)
        val (repairedAndUpdatedJson, totalCount) = insertRes.getOrThrow()
        assertEquals(3, totalCount)

        val strictRoot = JSONObject(repairedAndUpdatedJson)
        val arr = strictRoot.getJSONArray("characters_list")
        assertEquals(3, arr.length())
        assertEquals("жужа", arr.getJSONObject(0).getJSONObject("data").getString("name"))
        assertEquals("bad_kn1fe", arr.getJSONObject(1).getJSONObject("data").getString("name"))
        assertEquals("Третий", arr.getJSONObject(2).getJSONObject("data").getString("name"))
    }

    @Test
    fun `live scratch remote_box json parses cleanly if present`() {
        val scratchFile = File("/home/bad_kn1fe/.gemini/antigravity/brain/14ef1184-607a-4af6-ab9a-22befe62777a/scratch/remote_box.json")
        if (!scratchFile.exists()) return

        val context = ApplicationProvider.getApplicationContext<Context>()
        val raw = scratchFile.readText(Charsets.UTF_8)
        val catalog = StoreRepository(context).parseCatalog(raw)
        assertEquals(2, catalog.characters.size)
        assertTrue(catalog.characters.any { it.name == "жужа" })
        val customBot = catalog.characters[1]
        assertTrue(customBot.parsedKnowledgeCardItems().isNotEmpty())

        val extraChar = CharacterEntity(name = "ПроверкаВставки", avatarUri = "drawable://app_logo_black", greetingMessage = "Ок")
        val cardObj = CharacterSerializer.exportToJsonObject(extraChar, context)
        val inserted = GitHubBoxRepository.insertCharacterIntoBoxJson(raw, cardObj)
        assertTrue("Expected live remote_box repair+insert success: ${inserted.exceptionOrNull()}", inserted.isSuccess)
        assertEquals(3, inserted.getOrThrow().second)
    }

    @Test
    fun `replaceCharacterInBoxJson and removeCharacterFromBoxJson update count and list`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val botA = CharacterSerializer.exportToJsonObject(CharacterEntity(name = "BotA", avatarUri = "drawable://app_logo_black"), context)
        val botB = CharacterSerializer.exportToJsonObject(CharacterEntity(name = "BotB", avatarUri = "drawable://app_logo_black"), context)
        val botC = CharacterSerializer.exportToJsonObject(CharacterEntity(name = "BotC", avatarUri = "drawable://app_logo_black"), context)

        val (json1, count1) = GitHubBoxRepository.insertCharacterIntoBoxJson(null, botA).getOrThrow()
        assertEquals(1, count1)
        val (json2, count2) = GitHubBoxRepository.insertCharacterIntoBoxJson(json1, botB).getOrThrow()
        assertEquals(2, count2)

        val (replacedJson, replacedCount) = GitHubBoxRepository.replaceCharacterInBoxJson(json2, 0, botC).getOrThrow()
        assertEquals(2, replacedCount)
        val arrReplaced = JSONObject(replacedJson).getJSONArray("characters_list")
        assertEquals("BotC", arrReplaced.getJSONObject(0).getJSONObject("data").getString("name"))
        assertEquals("BotB", arrReplaced.getJSONObject(1).getJSONObject("data").getString("name"))

        val (removedJson, removedCount) = GitHubBoxRepository.removeCharacterFromBoxJson(replacedJson, 0).getOrThrow()
        assertEquals(1, removedCount)
        val arrRemoved = JSONObject(removedJson).getJSONArray("characters_list")
        assertEquals("BotB", arrRemoved.getJSONObject(0).getJSONObject("data").getString("name"))
        assertEquals("1", JSONObject(removedJson).getJSONObject("info").getString("character_number"))
    }

    @Test
    fun `validateBoxJson reports valid structure and count mismatch warnings`() {
        val mismatchJson = """
            {
              "info": { "ver": "1.0.0", "character_number": "99" },
              "characters_list": [ { "data": { "name": "TestBot" } } ]
            }
        """.trimIndent()
        val res = GitHubBoxRepository.validateBoxJson(mismatchJson)
        assertTrue(res.isValid)
        assertEquals(1, res.actualCount)
        assertEquals("99", res.declaredCount)
        assertTrue(res.warnings.any { it.contains("не совпадает") })
    }

    @Test
    fun `upsertPetInPetBoxJson and removePetFromPetBoxJson maintain pets_count`() {
        val initial = """
            {
              "ver": "1.0.0",
              "pets_count": 1,
              "pets": {
                "akira": "https://raw.githubusercontent.com/bad-kn1fe-cmd/box-of-untitledAI/main/pets/akira_classic.png"
              }
            }
        """.trimIndent()

        val (addedJson, addedCount) = GitHubBoxRepository.upsertPetInPetBoxJson(
            initial,
            "claude",
            "https://raw.githubusercontent.com/bad-kn1fe-cmd/box-of-untitledAI/main/pets/claude_classic.png"
        ).getOrThrow()
        assertEquals(2, addedCount)
        assertEquals(2, JSONObject(addedJson).getInt("pets_count"))
        assertTrue(JSONObject(addedJson).getJSONObject("pets").has("claude"))

        val (removedJson, removedCount) = GitHubBoxRepository.removePetFromPetBoxJson(addedJson, "akira").getOrThrow()
        assertEquals(1, removedCount)
        assertFalse(JSONObject(removedJson).getJSONObject("pets").has("akira"))
        assertTrue(JSONObject(removedJson).getJSONObject("pets").has("claude"))
    }
}
