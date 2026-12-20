#include <jni.h>
#include <string>
#include <vector>
#include <sstream>
#include <algorithm>

namespace {
std::string fromJString(JNIEnv* env, jstring value) {
    if (!value) return {};
    const char* chars = env->GetStringUTFChars(value, nullptr);
    std::string result(chars ? chars : "");
    if (chars) env->ReleaseStringUTFChars(value, chars);
    return result;
}
jstring toJString(JNIEnv* env, const std::string& value) {
    return env->NewStringUTF(value.c_str());
}
bool isWord(char c) {
    return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') ||
           (c >= '0' && c <= '9') || c == '_';
}
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_tahoe_thetext3_MainActivity_nativeFormatPawn(JNIEnv* env, jobject, jstring input) {
    const std::string source = fromJString(env, input);
    std::istringstream stream(source);
    std::string line, output;
    int depth = 0;
    bool inBlockComment = false;
    while (std::getline(stream, line)) {
        std::string trimmed = line;
        const auto first = trimmed.find_first_not_of(" \t\r");
        if (first == std::string::npos) {
            output += "\n";
            continue;
        }
        trimmed.erase(0, first);
        if (trimmed.rfind("}", 0) == 0 || trimmed.rfind("case ", 0) == 0 ||
            trimmed.rfind("default:", 0) == 0) depth = std::max(0, depth - (trimmed[0] == '}' ? 1 : 0));
        output.append(static_cast<size_t>(depth) * 4, ' ');
        output += trimmed;
        output += "\n";

        bool inString = false;
        char quote = 0;
        for (size_t i = 0; i < trimmed.size(); ++i) {
            const char c = trimmed[i];
            if (inBlockComment) {
                if (c == '*' && i + 1 < trimmed.size() && trimmed[i + 1] == '/') {
                    inBlockComment = false; ++i;
                }
                continue;
            }
            if (inString) {
                if (c == '\\') { ++i; continue; }
                if (c == quote) inString = false;
                continue;
            }
            if (c == '/' && i + 1 < trimmed.size() && trimmed[i + 1] == '/') break;
            if (c == '/' && i + 1 < trimmed.size() && trimmed[i + 1] == '*') {
                inBlockComment = true; ++i; continue;
            }
            if (c == '"' || c == '\'') { inString = true; quote = c; continue; }
            if (c == '{') ++depth;
            if (c == '}') depth = std::max(0, depth - 1);
        }
    }
    if (!source.empty() && source.back() != '\n') {
        // getline already emitted a newline for the final non-empty line.
    }
    return toJString(env, output);
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_tahoe_thetext3_MainActivity_nativeAnalyzePawn(JNIEnv* env, jobject, jstring input) {
    const std::string source = fromJString(env, input);
    int braces = 0, parens = 0;
    bool inString = false, inLineComment = false, inBlockComment = false;
    char quote = 0;
    for (size_t i = 0; i < source.size(); ++i) {
        const char c = source[i], next = i + 1 < source.size() ? source[i + 1] : '\0';
        if (inLineComment) { if (c == '\n') inLineComment = false; continue; }
        if (inBlockComment) { if (c == '*' && next == '/') { inBlockComment = false; ++i; } continue; }
        if (inString) { if (c == '\\') { ++i; continue; } if (c == quote) inString = false; continue; }
        if (c == '/' && next == '/') { inLineComment = true; ++i; continue; }
        if (c == '/' && next == '*') { inBlockComment = true; ++i; continue; }
        if (c == '"' || c == '\'') { inString = true; quote = c; continue; }
        if (c == '{') ++braces;
        if (c == '}') --braces;
        if (c == '(') ++parens;
        if (c == ')') --parens;
    }
    std::ostringstream report;
    report << "Thetext3 C++ Pawn Analyzer\n";
    report << "Characters: " << source.size() << "\n";
    report << "Lines: " << (source.empty() ? 0 : 1 + std::count(source.begin(), source.end(), '\n')) << "\n";
    if (braces != 0) report << "Warning: unbalanced braces (" << braces << ").\n";
    if (parens != 0) report << "Warning: unbalanced parentheses (" << parens << ").\n";
    if (inString || inBlockComment) report << "Warning: unterminated string or block comment.\n";
    if (braces == 0 && parens == 0 && !inString && !inBlockComment) report << "Basic structure checks passed.\n";
    report << "Note: this is a structural analyzer, not the Pawn compiler.";
    return toJString(env, report.str());
}
