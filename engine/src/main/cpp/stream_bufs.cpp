#include "stream_bufs.h"

#include <cstring>
#include <utility>

namespace baduk {

QueueInputBuf::int_type QueueInputBuf::underflow() {
  if (gptr() < egptr()) return traits_type::to_int_type(*gptr());
  if (!source_.pop(current_)) return traits_type::eof();
  current_.push_back('\n');
  char* begin = &current_[0];
  setg(begin, begin, begin + current_.size());
  return traits_type::to_int_type(*gptr());
}

void LineSinkBuf::append(const char* text, std::size_t count) {
  const char* end = text + count;
  while (text < end) {
    const char* lineBreak = static_cast<const char*>(std::memchr(text, '\n', static_cast<std::size_t>(end - text)));
    if (lineBreak == nullptr) {
      pending_.append(text, end);
      return;
    }
    pending_.append(text, lineBreak);
    std::string line;
    line.swap(pending_);
    sink_(std::move(line));
    text = lineBreak + 1;
  }
}

void LineSinkBuf::flushPartialLine() {
  std::lock_guard<std::mutex> lock(mutex_);
  if (pending_.empty()) return;
  std::string line;
  line.swap(pending_);
  sink_(std::move(line));
}

LineSinkBuf::int_type LineSinkBuf::overflow(int_type ch) {
  if (!traits_type::eq_int_type(ch, traits_type::eof())) {
    const char character = traits_type::to_char_type(ch);
    std::lock_guard<std::mutex> lock(mutex_);
    append(&character, 1);
  }
  return traits_type::not_eof(ch);
}

std::streamsize LineSinkBuf::xsputn(const char* text, std::streamsize count) {
  if (count <= 0) return 0;
  std::lock_guard<std::mutex> lock(mutex_);
  append(text, static_cast<std::size_t>(count));
  return count;
}

}  // namespace baduk
