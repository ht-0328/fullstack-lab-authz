package com.example.fullstacklab.authz.generated.model

import java.util.Objects
import com.example.fullstacklab.authz.generated.model.UserType
import com.fasterxml.jackson.annotation.JsonCreator
import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.annotation.JsonValue
import jakarta.validation.constraints.DecimalMax
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import jakarta.validation.Valid

/**
 * 認可を判定される主体（操作をしようとしている利用者）。fullstack-lab では、BFF が検証済みの JWT から組み立てる
 * @param id 利用者の ID。fullstack-lab では、BFF が JWT の sub を渡す
 * @param userType 
 * @param roles 社員のロール（社員に付ける権限の名前）の一覧で、社員の判定だけに使う。fullstack-lab では、ロールの名前は IdP のグループ名と同じ
 */
data class Subject(

    @param:JsonProperty("id", required = true)
    @get:JsonProperty("id", required = true) val id: kotlin.String,

    @field:Valid
    @param:JsonProperty("userType", required = true)
    @get:JsonProperty("userType", required = true) val userType: UserType,

    @param:JsonProperty("roles")
    @get:JsonProperty("roles") val roles: kotlin.collections.List<kotlin.String>? = null
) {

}

