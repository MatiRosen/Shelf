# R8 rules for the release build.
#
# None are needed today: Retrofit, kotlinx.serialization, Navigation's type-safe routes, Room and Hilt ship their own
# rules, and the app reads nothing by reflection or by resource name. Add a rule here only with a comment that says
# what breaks without it.
