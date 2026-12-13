## FakeStore API: writes are not persisted and missing ids return 200 with an empty body

- id: fakestore-api-writes-are-not-persisted-and-missing-ids-retur-20261211-025030
- type: knowledge
- status: active
- platform: android
- area: fakestore_api
- date: 2026-12-11
- verified: 2026-12-13

Verified against https://fakestoreapi.com on 2026-12-10.

- `GET /products` returns 20 products. There is no stock field. `rating.count` is the number of ratings, not sales.
- `GET /products/categories` returns 4 categories: `electronics`, `jewelery` (sic), `men's clothing`, `women's clothing`.
- `POST /products` answers with the sent body plus `id: 21`, but nothing is stored: the next `GET /products` still returns 20 items.
- `PUT /products/{id}` echoes the request body only (for example `{"id":1,"price":999}`). The product does not change.
- `GET /products/21` (an id that does not exist) answers **HTTP 200 with an empty body**, not 404. A Retrofit call typed as non-null `ProductDto` fails while parsing, so the client has to treat an empty body as "not found".
- `GET /carts` returns 7 carts with `products[].productId` and `quantity`. This is the only sales-like data the API has.
- There is no server-side paging or search. `GET /products?limit=5` returns 5 products, but `offset`, `page`, `skip`, `title` and `q` are ignored (checked on 2026-12-13). A large catalog has to be paged, searched and sorted locally.

Consequence: anything the app creates or edits (products, prices, stock) has to live in the local database. The API can only seed the catalog.
