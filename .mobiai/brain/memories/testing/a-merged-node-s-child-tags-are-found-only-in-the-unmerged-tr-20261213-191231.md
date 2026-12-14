## A merged node's child tags are found only in the unmerged tree

- id: a-merged-node-s-child-tags-are-found-only-in-the-unmerged-tr-20261213-191231
- type: testing_pattern
- status: active
- platform: android
- area: compose
- date: 2026-12-13
- verified: 2026-12-13

A clickable product card merges its children into one semantics node. A testTag on a child (the price) is not in the merged tree: find it with onNodeWithTag(tag, useUnmergedTree = true). A tag on a container (Surface) is not on its Text either: put the tag on the Text, or match the text inside the tagged container with hasAnyAncestor(hasTestTag(tag)) and hasText(...).

### Files
- app/src/test/kotlin/com/rosenlabs/shelf/feature/catalog/presentation/list/CatalogScreenTest.kt
- app/src/test/kotlin/com/rosenlabs/shelf/ShelfAppTest.kt
