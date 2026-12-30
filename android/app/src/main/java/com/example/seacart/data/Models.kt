package com.example.seacart.data

data class User(
    val id: Int, val name: String, val email: String, val role: String,
    val status: String, val store_id: Int?, val store_name: String?,
    val latitude: Double?, val longitude: Double?, val reason: String?
)

data class Session(val user: User, val accessToken: String, val refreshToken: String)
data class ResultMessage(val message: String)
data class CreatedOrder(val id: Int, val number: String)
data class Category(val id: Int, val name: String, val description: String = "")
data class Zone(val id: Int, val city: String, val district: String, val active: Int, val cod: Int)
data class Address(
    val id: Int, val label: String, val recipient: String, val phone: String,
    val city: String, val district: String, val street: String,
    val latitude: Double, val longitude: Double, val is_primary: Int
) {
    val full get() = "$street, $district, $city"
}

data class Product(
    val id: Int, val name: String, val category_id: Int, val category: String?,
    val grade: String, val freshness: String, val grams: Int, val price: Long,
    val stock: Int, val active: Int, val ordered: Int, val description: String?,
    val store_id: Int, val store_name: String, val store_status: String,
    val quantity: Int, val photo_id: Int?, val sample_photo: String?
) {
    val available get() = active == 1 && store_status == "Aktif" && stock >= quantity.coerceAtLeast(1)
}

data class Quote(
    val address: Address, val zone: Zone, val items: List<Product>, val subtotal: Long,
    val distance_meters: Int, val route_source: String, val shipping: Long,
    val total: Long, val quote_token: String
)

data class OrderItem(
    val product_id: Int, val name: String, val grade: String, val freshness: String,
    val grams: Int, val price: Long, val quantity: Int
)

data class Event(
    val action: String, val actor: String, val created_at: String, val reason: String?,
    val number: String?, val target: String?, val order_status: String?, val payment_status: String?
)

data class Complaint(
    val id: Int, val actor: String, val reason: String, val notes: String,
    val attachment_id: Int?, val decision: String?, val resolution: String?
)

data class Order(
    val id: Int, val number: String, val store_name: String, val buyer_id: Int,
    val status: String, val payment_status: String, val method: String, val total: Long,
    val subtotal: Long, val shipping: Long, val distance_meters: Int, val route_source: String,
    val created_at: String, val deadline: String?, val delivery_id: Int?, val proof_id: Int?,
    val settlement_ref: String?, val reference: String?, val destination: String?, val rejection: String?,
    val complaint_id: Int?, val can_force: Int, val can_payout: Int, val action: String?,
    val address: Address?, val items: List<OrderItem>?, val history: List<Event>?,
    val complaints: List<Complaint>?
)

data class Store(
    val id: Int, val name: String, val owner: String, val email: String,
    val status: String, val reason: String?, val latitude: Double, val longitude: Double
)
data class Mutation(val id: Int, val reference: String, val amount: Long, val destination: String, val order_id: Int?)
data class Count(val status: String, val count: Int)
data class Payout(val number: String, val reference: String, val amount: Long, val settled_at: String)

typealias Fields = Map<String, @JvmSuppressWildcards Any>
typealias Filters = Map<String, String>
data class Evidence(val content: ByteArray, val mime: String)
