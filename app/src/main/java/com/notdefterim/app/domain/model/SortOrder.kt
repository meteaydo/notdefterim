package com.notdefterim.app.domain.model

import com.notdefterim.app.R
import java.text.Collator

/** Not listesinin sırası. Sabitlenen notlar ve filtrenin öne aldıkları her zaman önce gelir. */
enum class NoteSortOrder(val titleResId: Int) {
  LAST_USED(R.string.sort_last_used),
  LAST_EDITED(R.string.sort_last_edited),
  OLDEST_EDITED(R.string.sort_last_changed),
  MOST_USED(R.string.sort_most_used),
  CREATED(R.string.sort_created),
  TITLE(R.string.sort_title_az);

  fun comparator(collator: Collator = Collator.getInstance()): Comparator<Note> = when (this) {
    // Açılma ya da düzenlenme, hangisi daha yakınsa
    LAST_USED -> compareByDescending { it.lastUsedAt?.let { used -> maxOf(used, it.updatedAt) } ?: it.updatedAt }
    LAST_EDITED -> compareByDescending { it.updatedAt }
    OLDEST_EDITED -> compareBy { it.updatedAt }
    // Açılma sayısı; eşitlikte son düzenlenen önce
    MOST_USED -> compareByDescending<Note> { it.viewCount }.thenByDescending { it.updatedAt }
    CREATED -> compareByDescending { it.createdAt }
    // Başlıksız notlar sonda, kendi aralarında son düzenlenen önce
    TITLE -> compareBy<Note> { it.title.isBlank() }
      .then(compareBy(collator) { it.title.trim() })
      .thenByDescending { it.updatedAt }
  }

  companion object {
    fun fromName(name: String?): NoteSortOrder = entries.firstOrNull { it.name == name } ?: LAST_USED
  }
}

/** Parola listesinin sırası. */
enum class PasswordSortOrder(val titleResId: Int) {
  /** Hiç değiştirilmeyenler oluşturulma zamanıyla; en yeni başta */
  RECENTLY_CHANGED(R.string.sort_last_edited),
  /** Hiç değiştirilmeyenler oluşturulma zamanıyla; en eski başta (değiştirme sırası gelenler) */
  LAST_CHANGED(R.string.sort_last_changed),
  MOST_USED(R.string.sort_most_used),
  NAME(R.string.sort_name_az);

  /** [usageOf]: "En sık kullanılan" sırasında kullanılacak sayı (liste açıkken sabit tutulabilsin diye) */
  fun comparator(
    collator: Collator = Collator.getInstance(),
    usageOf: (Password) -> Int = { it.usageCount }
  ): Comparator<Password> = when (this) {
    RECENTLY_CHANGED -> compareByDescending { it.updatedAt ?: it.createdAt }
    LAST_CHANGED -> compareBy { it.updatedAt ?: it.createdAt }
    // Son eşitlik kayıt numarasıyla bozulur; yoksa veritabanının (kullanım sayısına göre) sırası
    // devreye girip sabit tutulan sırayı bozuyordu
    MOST_USED -> compareByDescending<Password> { usageOf(it) }
      .thenByDescending { it.createdAt }
      .thenByDescending { it.id }
    NAME -> compareBy(collator) { it.platformName.trim() }
  }

  companion object {
    fun fromName(name: String?): PasswordSortOrder = entries.firstOrNull { it.name == name } ?: MOST_USED
  }
}
