### Breaking changes

- Appended `MarmotStatus::ReferenceUnrepresentable = 137` (`mdk#2362`); exhaustive C switches on `MarmotStatus` must handle it.

### Added

- The C ABI gains `marmot_decode_reference`: a client-free decode of one Nostr reference token for a `MarmotReferenceContext`
  discriminant (0 Identity, 1 Event, 2 Prose — the enum is exported in the generated header, so C callers pass its
  `MARMOT_REFERENCE_CONTEXT_*` constants instead of hard-coding the numbers), writing an owned `MarmotDecodedReference` (typed
  target plus untrusted relay, author and kind hints) or, for a bounded failure, NULL with a `MarmotReferenceDecodeError` reason
  while still returning `MARMOT_STATUS_OK`. Free the record with the new `marmot_decoded_reference_free` (mdk#2362). A reference
  that decodes but whose target carries a U+0000 byte — which a NUL-terminated C string cannot hold unaltered — returns
  `MARMOT_STATUS_REFERENCE_UNREPRESENTABLE` (137), sets `*out` to NULL, and leaves `*out_reason` unchanged, instead of
  silently altering the identifier; the uniffi surface is unaffected. The hints cannot carry a U+0000: relay hints are
  WHATWG-serialized relay URLs (C0 controls percent-encode in the path, NUL hosts are refused at parse) and the author
  hint is lowercase hex. Matching headers/libraries required.
