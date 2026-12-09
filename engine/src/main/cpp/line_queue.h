// A thread-safe queue of text lines. It carries text between the app's threads and KataGo's threads.
#pragma once

#include <condition_variable>
#include <cstddef>
#include <deque>
#include <mutex>
#include <string>

namespace baduk {

class LineQueue {
 public:
  // maxLines == 0 means "no limit". With a limit, the oldest line is dropped when the queue is full.
  explicit LineQueue(std::size_t maxLines = 0) : maxLines_(maxLines) {}

  // Adds a line. Does nothing after close().
  void push(std::string line);

  // Waits for the next line. Returns false when the queue is closed and empty.
  bool pop(std::string& line);

  // Wakes every waiting reader. Readers still get the lines that are left, then "false".
  void close();

  // Empties the queue and opens it again.
  void reset();

 private:
  std::mutex mutex_;
  std::condition_variable changed_;
  std::deque<std::string> lines_;
  std::size_t maxLines_;
  bool closed_ = false;
};

}  // namespace baduk
