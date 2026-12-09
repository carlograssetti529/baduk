// Turns the recogniser's result into the text that crosses to Kotlin.
#pragma once

#include <string>

#include <GobanRecogCpp.hpp>

namespace baduk {

// One "key=value" line per fact; the Kotlin side reads it in RecognitionText.kt. Example:
//
//   status=ok
//   size=9
//   confidence=0.52583900000000003
//   source=slab
//   corners=222,354,750,356,775,895,155,890
//   row=.........
//   row=...B.....        (one line per row of the board, top row first)
//
// "corners" is left out when the recogniser did not get as far as finding the grid.
std::string recognitionText(const GobanRecogResult& result);

// The text for a failure that happened outside the recogniser, e.g. failureText("bad_input").
std::string failureText(const std::string& reason);

}  // namespace baduk
