package dev.ipf.marmotkit

// Host-smoke decode checks for the generated reference binding (mdk#2362).
// The parser matrix stays in Rust (generated_reference_binding.rs); here the
// same three checks run through the generated Kotlin surface a real host
// calls. decodeReference is a pure decoder, so no client, account or relay is
// touched and the smoke runs offline.
//
// The tokens are the SDK-built fixtures the Rust binding test pins (the
// nostr SDK's TLV order is authoritative; never hand-roll bech32 here).
fun main() {
    val accountIdHex = "3bf0c63fcb93463435af6a2e9c8d6b7d8f3f3f3c8e7e7e7e7e7e7e7e7e7e7e7e"
    val eventIdHex = "0e6d5c4b3a29180f0e6d5c4b3a29180f0e6d5c4b3a29180f0e6d5c4b3a29180f"
    val note = "note1pek4cje69yvq7rndt39n52gcpu8x6hzt8g53srcwd4wykw3frq8sw5t3zk"
    val nevent =
        "nevent1qqsqum2ufvazjxq0pek4cje69yvq7rndt39n52gcpu8x6hzt8g53srczyqalp33lewf5vdp44a4za8yddd7c70el8j88uln70el8uln70el8uqcyqqqqqqgpzdmhxue69uhhyetvv9ujuetcv9khqmr92fl57j"
    val relayHint = "wss://relay.example"

    // A note and an nevent for the same event decode to the same target.
    val fromNote = decodeReference(note, ReferenceContextFfi.PROSE)
    val fromNevent = decodeReference(nevent, ReferenceContextFfi.PROSE)
    val noteTarget = fromNote.target as? ReferenceTargetFfi.Event
        ?: error("a note must decode to the event target, got ${fromNote.target}")
    val neventTarget = fromNevent.target as? ReferenceTargetFfi.Event
        ?: error("an nevent must decode to the event target, got ${fromNevent.target}")
    check(noteTarget == neventTarget) { "same event id, same lifted target" }
    check(noteTarget.eventIdHex == eventIdHex) { "the target crosses as lowercase hex" }
    check(
        fromNote.relayHints.isEmpty() && fromNote.authorHint == null && fromNote.kindHint == null
    ) { "a bare note carries no hints" }

    // The nevent keeps its relay, author and kind hints: the binding may not
    // drop them.
    check(fromNevent.relayHints == listOf(relayHint)) { "relay hints survive" }
    check(fromNevent.authorHint == accountIdHex) { "author hint survives as lowercase hex" }
    check(fromNevent.kindHint == 1u.toUShort()) { "the nevent kind crosses as its integer value" }

    // Bare hex is ambiguous in prose (a bare 32 bytes is both an event id and
    // a public key): the typed Malformed error surfaces through the binding.
    for (hex in listOf(accountIdHex, eventIdHex)) {
        try {
            decodeReference(hex, ReferenceContextFfi.PROSE)
            error("bare hex under Prose must fail as Malformed: $hex")
        } catch (error: ReferenceDecodeErrorFfi.Malformed) {
        }
    }

    println("Kotlin reference decode smoke passed")
}
