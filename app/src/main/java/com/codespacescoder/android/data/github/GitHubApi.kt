package com.codespacescoder.android.data.github

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface GitHubApi {

    @GET("user")
    suspend fun me(): UserDto

    @GET("user/repos")
    suspend fun listRepos(
        @Query("per_page") perPage: Int = 100,
        @Query("sort") sort: String = "updated",
    ): List<RepoDto>

    @GET("repos/{owner}/{repo}")
    suspend fun getRepo(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
    ): RepoDto

    @GET("user/codespaces")
    suspend fun listCodespaces(): List<CodeSpaceDto>

    @POST("repos/{owner}/{repo}/codespaces")
    suspend fun createCodespace(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body body: CreateCodeSpaceRequest,
    ): CodeSpaceDto

    @POST("user/codespaces/{name}/start")
    suspend fun startCodespace(@Path("name") name: String): CodeSpaceDto

    @POST("user/codespaces/{name}/stop")
    suspend fun stopCodespace(@Path("name") name: String): CodeSpaceDto

    @DELETE("user/codespaces/{name}")
    suspend fun deleteCodespace(@Path("name") name: String)

    @GET("repos/{owner}/{repo}/contents/{path}")
    suspend fun getFile(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path(value = "path", encoded = true) path: String,
        @Query("ref") ref: String?,
    ): ContentDto

    @PUT("repos/{owner}/{repo}/contents/{path}")
    suspend fun putFile(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path(value = "path", encoded = true) path: String,
        @Body body: UpdateFileRequest,
    ): ContentDto
}