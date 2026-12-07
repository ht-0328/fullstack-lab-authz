package com.example.fullstacklab.authz.generated.model

import java.util.Objects
import com.fasterxml.jackson.annotation.JsonProperty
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
 * 認可の判定のレスポンス。許可するかどうかと、その理由を返す
 * @param allowed 許可するかどうか。true は許可、false は拒否
 * @param reason 判定の理由を表す文字列で、開発者が判定を追うために使う。fullstack-lab では、BFF は利用者の画面に出さない
 */
data class DecisionResponse(

    @param:JsonProperty("allowed", required = true)
    @get:JsonProperty("allowed", required = true) val allowed: kotlin.Boolean,

    @param:JsonProperty("reason", required = true)
    @get:JsonProperty("reason", required = true) val reason: kotlin.String
) {

}

