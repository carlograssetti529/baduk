#include "recognition_text.h"

#include <cstddef>
#include <cstdio>

namespace baduk {

namespace {

// A value must stay on its own line, whatever an error message contains.
std::string oneLine(std::string text) {
  for (char& c : text) {
    if (c == '\n' || c == '\r') c = ' ';
  }
  return text;
}

// "%.17g" prints a double so that reading it back gives exactly the same number.
std::string number(double value) {
  char buffer[40];
  std::snprintf(buffer, sizeof(buffer), "%.17g", value);
  return buffer;
}

}  // namespace

std::string recognitionText(const GobanRecogResult& result) {
  std::string text;
  text += "status=" + oneLine(result.status) + "\n";
  text += "size=" + std::to_string(result.boardSize) + "\n";
  text += "confidence=" + number(result.confidence) + "\n";
  text += "source=" + oneLine(result.quadSource) + "\n";
  if (result.corners.size() == 8) {
    text += "corners=";
    for (std::size_t i = 0; i < result.corners.size(); ++i) {
      if (i > 0) text += ",";
      text += number(result.corners[i]);
    }
    text += "\n";
  }
  for (const std::string& row : result.rows) {
    text += "row=" + oneLine(row) + "\n";
  }
  return text;
}

std::string failureText(const std::string& reason) {
  GobanRecogResult result;
  result.status = "failed:" + reason;
  return recognitionText(result);
}

}  // namespace baduk
