package io.github.realmrlogan.gamekit.gl

import org.junit.Assert.assertEquals
import org.junit.Test

class ShaderTest {
    @Test fun `a define goes under the version line`() =
        assertEquals("#version 300 es\n#define SHADOW\nvoid main() {}", "#version 300 es\nvoid main() {}".defining("SHADOW"))
}
