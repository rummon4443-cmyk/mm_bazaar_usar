package com.mmbazaar.user.auth
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
class SignUpUseCaseTest {
 private class FakeRepository:AuthRepository {
  var submitted:SignUpRequest?=null
  override suspend fun signIn(request:SignInRequest)=AuthUser("id",request.email)
  override suspend fun signUp(request:SignUpRequest):AuthResult.Registered { submitted=request;return AuthResult.Registered(null,true) }
  override suspend fun requestPasswordReset(email:String) {}
  override suspend fun signOut() {}
 }
 @Test fun rejectsInvalidBangladeshPhoneBeforeRepositoryCall()= runBlocking {
  val repo=FakeRepository()
  val failure=runCatching { SignUpUseCase(repo)(SignUpRequest("a@b.com","secret1","Customer","01234567890")) }.exceptionOrNull()
  assertTrue(failure is IllegalArgumentException)
  assertEquals(null,repo.submitted)
 }
 @Test fun acceptsValidBangladeshPhone()= runBlocking {
  val repo=FakeRepository()
  SignUpUseCase(repo)(SignUpRequest("a@b.com","secret1","Customer","01712345678"))
  assertEquals("01712345678",repo.submitted?.phone)
 }
}
