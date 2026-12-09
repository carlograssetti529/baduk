// Stream buffers that connect KataGo's std::cin / std::cout / std::cerr to LineQueues.
//
// KataGo's analysis engine is written as a command-line program: it reads requests from standard input and
// writes answers to standard output. Inside an Android app there is no usable standard input or output,
// so the engine host swaps in these buffers instead.
#pragma once

#include <cstddef>
#include <functional>
#include <mutex>
#include <streambuf>
#include <string>

#include "line_queue.h"

namespace baduk {

// Input side: every line pushed to the queue is read by the stream as one line of text.
// A closed, empty queue reads as end-of-file.
class QueueInputBuf : public std::streambuf {
 public:
  explicit QueueInputBuf(LineQueue& source) : source_(source) {}

 protected:
  int_type underflow() override;

 private:
  LineQueue& source_;
  std::string current_;
};

// Output side: collects what is written and hands every completed line to `sink`.
// Safe to write to from several threads.
class LineSinkBuf : public std::streambuf {
 public:
  using Sink = std::function<void(std::string&&)>;
  explicit LineSinkBuf(Sink sink) : sink_(std::move(sink)) {}

  // Hands over text that was written without a final line break. Call before the buffer goes away.
  void flushPartialLine();

 protected:
  int_type overflow(int_type ch) override;
  std::streamsize xsputn(const char* text, std::streamsize count) override;

 private:
  void append(const char* text, std::size_t count);  // callers hold mutex_

  std::mutex mutex_;
  std::string pending_;
  Sink sink_;
};

}  // namespace baduk
