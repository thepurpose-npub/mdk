import Foundation

// Host-smoke decode checks for the generated reference binding (mdk#2362).
// The parser matrix stays in Rust (generated_reference_binding.rs); here the
// same three checks run through the generated Swift surface a real host
// calls. decodeReference is a pure decoder, so no client, account or relay is
// touched and the smoke runs offline.
//
// The tokens are the SDK-built fixtures the Rust binding test pins (the
// nostr SDK's TLV order is authoritative; never hand-roll bech32 here).
@main
struct ReferenceSmoke {
    static func main() throws {
        let accountIdHex = "3bf0c63fcb93463435af6a2e9c8d6b7d8f3f3f3c8e7e7e7e7e7e7e7e7e7e7e7e"
        let eventIdHex = "0e6d5c4b3a29180f0e6d5c4b3a29180f0e6d5c4b3a29180f0e6d5c4b3a29180f"
        let note = "note1pek4cje69yvq7rndt39n52gcpu8x6hzt8g53srcwd4wykw3frq8sw5t3zk"
        let nevent =
            "nevent1qqsqum2ufvazjxq0pek4cje69yvq7rndt39n52gcpu8x6hzt8g53srczyqalp33lewf5vdp44a4za8yddd7c70el8j88uln70el8uln70el8uqcyqqqqqqgpzdmhxue69uhhyetvv9ujuetcv9khqmr92fl57j"
        let relayHint = "wss://relay.example"

        // A note and an nevent for the same event decode to the same target.
        let fromNote = try decodeReference(reference: note, context: .prose)
        let fromNevent = try decodeReference(reference: nevent, context: .prose)
        guard case .event(let noteEventIdHex) = fromNote.target else {
            preconditionFailure("a note must decode to the event target, got \(fromNote.target)")
        }
        guard case .event(let neventEventIdHex) = fromNevent.target else {
            preconditionFailure("an nevent must decode to the event target, got \(fromNevent.target)")
        }
        precondition(noteEventIdHex == neventEventIdHex, "same event id, same lifted target")
        precondition(noteEventIdHex == eventIdHex, "the target crosses as lowercase hex")
        precondition(
            fromNote.relayHints.isEmpty && fromNote.authorHint == nil && fromNote.kindHint == nil,
            "a bare note carries no hints"
        )

        // The nevent keeps its relay, author and kind hints: the binding may
        // not drop them.
        precondition(fromNevent.relayHints == [relayHint], "relay hints survive")
        precondition(fromNevent.authorHint == accountIdHex, "author hint survives as lowercase hex")
        precondition(fromNevent.kindHint == 1, "the nevent kind crosses as its integer value")

        // Bare hex is ambiguous in prose (a bare 32 bytes is both an event id
        // and a public key): the typed Malformed error surfaces through the
        // binding.
        for hex in [accountIdHex, eventIdHex] {
            do {
                _ = try decodeReference(reference: hex, context: .prose)
                preconditionFailure("bare hex under Prose must fail as Malformed: \(hex)")
            } catch ReferenceDecodeErrorFfi.Malformed {
            }
        }

        print("Swift reference decode smoke passed")
    }
}
