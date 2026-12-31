// Defends against an output shown with a false name or icon, one that cannot play music, a dialog that comes back, or an
// icon left on the widget for something no longer there.
package com.dientuki.blaster

import android.bluetooth.BluetoothClass
import android.media.AudioDeviceInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val MODEL = "moto g(7) plus"

private val speaker = PHONE_SPEAKER
private val wired = SoundOutput(OutputKind.Wired)
private val headphones = SoundOutput(OutputKind.Bluetooth, "OpenRun Pro")

class OutputsTest {
    private fun of(type: Int, name: String? = null) = soundOutput(type, name, MODEL)

    @Test
    fun `speaker and wired headphones take the text of Blaster, whatever the phone says`() {
        assertEquals(speaker, of(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, MODEL))
        assertEquals(wired, of(AudioDeviceInfo.TYPE_WIRED_HEADPHONES, "h2w"))
        assertEquals(wired, of(AudioDeviceInfo.TYPE_WIRED_HEADSET))
        assertEquals(R.string.output_speaker, speaker.kind.text)
        assertEquals(R.string.output_wired, wired.kind.text)
    }

    @Test
    fun `Bluetooth, USB and others keep their own name`() {
        assertEquals(headphones, of(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, "OpenRun Pro"))
        assertEquals(SoundOutput(OutputKind.Usb, "DAC"), of(AudioDeviceInfo.TYPE_USB_HEADSET, "DAC"))
        assertEquals(SoundOutput(OutputKind.Other, "TV"), of(AudioDeviceInfo.TYPE_HDMI, "TV"))
    }

    @Test
    fun `without a name the kind is shown alone`() {
        for (name in listOf(null, "", "  ", MODEL, "C0:86:B3:66:C6:3E", "card_c0-86-b3-66-c6-3e")) {
            assertNull(name, of(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, name)!!.name)
        }
        assertEquals(R.string.output_bluetooth, of(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)!!.kind.text)
        assertEquals(R.string.output_usb, of(AudioDeviceInfo.TYPE_USB_DEVICE)!!.kind.text)
        assertEquals(R.string.output_other, of(AudioDeviceInfo.TYPE_HDMI)!!.kind.text)
    }

    @Test
    fun `the earpiece and those only for calls or not heard do not count`() {
        val none = listOf(
            AudioDeviceInfo.TYPE_BUILTIN_EARPIECE,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_TELEPHONY,
            AudioDeviceInfo.TYPE_REMOTE_SUBMIX,
        )
        none.forEach { assertNull(of(it, "x")) }
    }

    @Test
    fun `an output is listed once, with the speaker last and always there`() {
        assertEquals(listOf(speaker), listedOutputs(emptyList()))
        assertEquals(listOf(headphones, speaker), listedOutputs(listOf(speaker, headphones, headphones, speaker)))
    }

    @Test
    fun `Android uses the Bluetooth route, then what is plugged in, then the speaker`() {
        val all = listOf(headphones, wired, speaker)
        assertEquals(headphones, systemOutput(all, bluetooth = true))
        assertEquals(wired, systemOutput(all, bluetooth = false))
        assertEquals(speaker, systemOutput(listOf(headphones, speaker), bluetooth = false))
        assertEquals(speaker, systemOutput(listOf(speaker), bluetooth = true))
    }

    @Test
    fun `the output given is shown, not the one asked for`() {
        assertEquals(headphones, shownOutput(headphones, playing = true, choice = speaker, system = headphones))
        assertEquals(speaker, shownOutput(headphones, playing = false, choice = speaker, system = headphones))
        assertEquals(headphones, shownOutput(speaker, playing = false, choice = null, system = headphones))
        assertEquals(headphones, shownOutput(null, playing = true, choice = null, system = headphones))
    }

    @Test
    fun `a disconnection loses the choice gone and forgets a speaker with nothing to choose`() {
        assertEquals(ChoiceFate.Kept, fateOf(null, listOf(speaker)))
        assertEquals(ChoiceFate.Kept, fateOf(speaker, listOf(headphones, speaker)))
        assertEquals(ChoiceFate.Kept, fateOf(headphones, listOf(headphones, speaker)))
        assertEquals(ChoiceFate.Lost, fateOf(headphones, listOf(speaker)))
        assertEquals(ChoiceFate.Lost, fateOf(wired, listOf(headphones, speaker)))
        assertEquals(ChoiceFate.Forgotten, fateOf(speaker, listOf(speaker)))
    }

    @Test
    fun `a choice is obeyed only by its own output`() {
        assertEquals(true, obeyed(null, speaker))
        assertEquals(true, obeyed(speaker, speaker))
        assertEquals(false, obeyed(speaker, headphones))
        assertEquals(false, obeyed(speaker, null))
    }

    @Test
    fun `each kind of device has its icon, and anything else the Bluetooth logo`() {
        val looks = mapOf(
            BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES to BluetoothLook.Headphones,
            BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET to BluetoothLook.Headphones,
            BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER to BluetoothLook.Loudspeaker,
            BluetoothClass.Device.AUDIO_VIDEO_PORTABLE_AUDIO to BluetoothLook.Loudspeaker,
            BluetoothClass.Device.AUDIO_VIDEO_HIFI_AUDIO to BluetoothLook.Loudspeaker,
            BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO to BluetoothLook.Car,
            BluetoothClass.Device.AUDIO_VIDEO_HANDSFREE to BluetoothLook.Unknown,
            BluetoothClass.Device.AUDIO_VIDEO_UNCATEGORIZED to BluetoothLook.Unknown,
            0x2345 to BluetoothLook.Unknown,
        )
        looks.forEach { (number, look) -> assertEquals("$number", look, lookOfClass(number)) }
        assertEquals(BluetoothLook.Unknown, lookOfClass(null))
        assertEquals(BluetoothLook.Headphones, lookOfType(AudioDeviceInfo.TYPE_HEARING_AID))
        assertEquals(BluetoothLook.Headphones, lookOfType(AudioDeviceInfo.TYPE_BLE_HEADSET))
        assertEquals(BluetoothLook.Loudspeaker, lookOfType(AudioDeviceInfo.TYPE_BLE_SPEAKER))
        assertNull(lookOfType(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP))
    }

    @Test
    fun `the permission is asked for once, on Android 12, only for a device that cannot be told without it`() {
        val unknown = OutputState(listOf(headphones, speaker))
        val known = unknown.copy(looks = mapOf(headphones to BluetoothLook.Headphones))
        val wiredOnly = OutputState(listOf(wired, speaker))
        assertEquals(true, asksBluetoothPermission(31, allowed = false, asked = false, unknown))
        assertEquals(false, asksBluetoothPermission(30, allowed = false, asked = false, unknown))
        assertEquals(false, asksBluetoothPermission(31, allowed = true, asked = false, unknown))
        assertEquals(false, asksBluetoothPermission(31, allowed = false, asked = true, unknown))
        assertEquals(false, asksBluetoothPermission(31, allowed = false, asked = false, known))
        assertEquals(false, asksBluetoothPermission(31, allowed = false, asked = false, wiredOnly))
    }

    @Test
    fun `the widget shows the output in use, and only while it sounds what Android would not tell it of`() {
        fun state(vararg outputs: SoundOutput, used: SoundOutput = outputs.first()) =
            OutputState(outputs.toList() + speaker, used = used)

        assertNull(widgetOutput(OutputState(), allowed = true, playing = true))
        assertEquals(headphones, widgetOutput(state(headphones), allowed = true, playing = false))
        assertEquals(speaker, widgetOutput(state(headphones, used = speaker), allowed = true, playing = false))
        assertNull(widgetOutput(state(headphones), allowed = false, playing = false))
        assertEquals(headphones, widgetOutput(state(headphones), allowed = false, playing = true))
        val usb = SoundOutput(OutputKind.Usb, "DAC")
        for (cable in listOf(wired, usb)) {
            assertNull(widgetOutput(state(cable), allowed = true, playing = false))
            assertEquals(cable, widgetOutput(state(cable), allowed = true, playing = true))
            assertNull(widgetOutput(state(headphones, cable), allowed = true, playing = false))
        }
    }
}
