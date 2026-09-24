package com.example.ai.monitoring

import com.example.ai.GeminiClient

class ModelRouter(private val geminiClient: GeminiClient = GeminiClient()) {

    suspend fun executeRolePrompt(
        role: ModelRole,
        prompt: String
    ): Result<String> {
        return geminiClient.generateText(prompt, model = role.modelName)
    }

    fun getModelForRole(role: ModelRole): String {
        return role.modelName
    }
}
