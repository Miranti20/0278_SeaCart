package com.example.seacart.data

import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.http.*

interface AuthApi {
    @POST("auth/login") suspend fun login(@Body body: Fields): Session
    @POST("auth/register") suspend fun register(@Body body: Fields): ResultMessage
    @POST("auth/logout") suspend fun logout(@Body body: Fields): ResultMessage
    @POST("auth/refresh") fun refresh(@Body body: Fields): Call<Session>
}

interface SeaApi {
    @GET("me") suspend fun me(): User
    @GET("products") suspend fun products(@QueryMap filters: Filters): List<Product>
    @GET("products/{id}") suspend fun product(@Path("id") id: Int): Product
    @GET("categories") suspend fun categories(@Query("q") q: String = ""): List<Category>
    @GET("zones") suspend fun zones(@Query("q") q: String): List<Zone>
    @GET("cart") suspend fun cart(@Query("q") q: String = ""): List<Product>
    @GET("addresses") suspend fun addresses(@Query("q") q: String = ""): List<Address>
    @GET("orders") suspend fun orders(@QueryMap filters: Filters): List<Order>
    @GET("orders/{id}") suspend fun order(@Path("id") id: Int): Order
    @POST("orders/quote") suspend fun quote(@Body body: Fields): Quote
    @POST("orders") suspend fun checkout(@Header("Idempotency-Key") key: String, @Body body: Fields): CreatedOrder
    @GET("stores") suspend fun stores(@Query("q") q: String): List<Store>
    @GET("dashboard") suspend fun dashboard(): List<Count>
    @GET("audit") suspend fun audit(@Query("page") page: Int): List<Event>
    @GET("payouts") suspend fun payouts(@Query("page") page: Int): List<Payout>
    @GET("mutations") suspend fun mutations(): List<Mutation>
    @GET("files/{id}") suspend fun evidence(@Path("id") id: Int): ResponseBody

    @POST suspend fun post(@Url path: String, @Body body: Fields): ResultMessage
    @PUT suspend fun put(@Url path: String, @Body body: Fields): ResultMessage
    @PATCH suspend fun patch(@Url path: String, @Body body: Fields): ResultMessage
    @DELETE suspend fun delete(@Url path: String): ResultMessage
    @POST suspend fun sendFile(@Url path: String, @Body body: MultipartBody): ResultMessage
    @PUT suspend fun updateFile(@Url path: String, @Body body: MultipartBody): ResultMessage
}
