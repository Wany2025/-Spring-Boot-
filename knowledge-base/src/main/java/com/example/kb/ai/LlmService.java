package com.example.kb.ai;

public interface LlmService {

/**
 * 生成字符串的方法
 * @param systemPrompt 系统提示信息，用于生成内容的上下文指导
 * @param userPrompt 用户提示信息，用于生成内容的具体要求
 * @param json 是否使用JSON格式返回结果，true表示返回JSON格式，false表示返回普通字符串
 * @return 根据系统提示和用户提示生成的字符串内容，格式由json参数决定
 */
    String generate(String systemPrompt, String userPrompt, boolean json);
}
