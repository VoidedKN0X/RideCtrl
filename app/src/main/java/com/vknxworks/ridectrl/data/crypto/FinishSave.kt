package com.vknxworks.ridectrl.data.crypto

import java.io.File

/**
 * Puts a save that was written out in [tmp] but never took the place of [file] there after all, when [file] is missing:
 * [tmp] is then the only copy. False: that didn't work, so [tmp] must not be written over. One that doesn't open
 * ([opens]) was cut off halfway and is no copy.
 */
internal fun finishSave(file: File, tmp: File, opens: (File) -> Boolean): Boolean =
    file.exists() || !tmp.exists() || !opens(tmp) || tmp.renameTo(file)
