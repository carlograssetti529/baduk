#include "line_queue.h"

#include <utility>

namespace baduk {

void LineQueue::push(std::string line) {
  {
    std::lock_guard<std::mutex> lock(mutex_);
    if (closed_) return;
    if (maxLines_ != 0 && lines_.size() >= maxLines_) lines_.pop_front();
    lines_.push_back(std::move(line));
  }
  changed_.notify_one();
}

bool LineQueue::pop(std::string& line) {
  std::unique_lock<std::mutex> lock(mutex_);
  changed_.wait(lock, [this] { return closed_ || !lines_.empty(); });
  if (lines_.empty()) return false;
  line = std::move(lines_.front());
  lines_.pop_front();
  return true;
}

void LineQueue::close() {
  {
    std::lock_guard<std::mutex> lock(mutex_);
    closed_ = true;
  }
  changed_.notify_all();
}

void LineQueue::reset() {
  std::lock_guard<std::mutex> lock(mutex_);
  lines_.clear();
  closed_ = false;
}

}  // namespace baduk
