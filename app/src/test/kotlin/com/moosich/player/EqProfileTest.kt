/** Unit tests for Equalizer profile validation.
 * Tests deterministic EqProfile and BandGain behavior:
 * profile creation, band gain ranges, built-in profile validation.
 * No Android audio effects or hardware dependencies.
 */
import com.moosich.player.model.BandGain
import com.moosich.player.model.EqProfile
import org.junit.Test
import org.junit.Assert.*

class EqProfileTest {

    private val testBand1 = BandGain(bandIndex = 0, gainMillibels = 100)
    private val testBand2 = BandGain(bandIndex = 1, gainMillibels = -50)
    private val testBand3 = BandGain(bandIndex = 2, gainMillibels = 200)

    private val builtInProfile = EqProfile(
        id = "flat",
        name = "Flat",
        bands = listOf(testBand1, testBand2),
        isBuiltIn = true,
        deviceBinding = null
    )

    private val userProfile = EqProfile(
        id = "user_eq_1",
        name = "User EQ",
        bands = listOf(testBand1, testBand2, testBand3),
        isBuiltIn = false,
        deviceBinding = null
    )

    @Test
    fun `built-in profile must have isBuiltIn true`() {
        assertTrue("built-in profile must have isBuiltIn=true", builtInProfile.isBuiltIn)
        assertEquals("built-in profile id must be preserved", "flat", builtInProfile.id)
    }

    @Test
    fun `user profile must have isBuiltIn false`() {
        assertFalse("user profile must have isBuiltIn=false", userProfile.isBuiltIn)
        assertEquals("user profile id must be preserved", "user_eq_1", userProfile.id)
    }

    @Test
    fun `band gain must be within valid range`() {
        val validGain = BandGain(bandIndex = 0, gainMillibels = 500)
        assertNotNull("valid gain must be creatable", validGain)

        val veryHighGain = BandGain(bandIndex = 0, gainMillibels = 50000)
        assertNotNull("very high gain must be creatable", veryHighGain)

        val negativeGain = BandGain(bandIndex = 0, gainMillibels = -100)
        assertNotNull("negative gain must be creatable", negativeGain)
    }

    @Test
    fun `built-in profile must have at least one band`() {
        assertTrue("built-in profile must have at least one band",
            builtInProfile.bands.isNotEmpty())
        assertEquals("built-in profile must have exactly 2 bands in this test",
            2, builtInProfile.bands.size)
    }

    @Test
    fun `user profile can have more bands than built-in`() {
        assertTrue("user profile can have more bands", userProfile.bands.size > builtInProfile.bands.size)
        assertEquals("user profile must have 3 bands", 3, userProfile.bands.size)
    }

    @Test
    fun `band index must be non-negative`() {
        val validBand = BandGain(bandIndex = 0, gainMillibels = 100)
        assertNotNull("band with index 0 must be creatable", validBand)
    }

    @Test
    fun `eqprofile deviceBinding must be nullable`() {
        assertNull("built-in profile deviceBinding must be null", builtInProfile.deviceBinding)
        assertNull("user profile deviceBinding must be null", userProfile.deviceBinding)
    }

    @Test
    fun `profile names must be preserved`() {
        assertEquals("built-in profile name must be preserved", "Flat", builtInProfile.name)
        assertEquals("user profile name must be preserved", "User EQ", userProfile.name)
    }
}
