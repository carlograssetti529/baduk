#include "engine_host.h"

#include <android/log.h>
#include <pthread.h>

#include <cstddef>
#include <exception>
#include <iostream>
#include <vector>

#include "main.h"  // KataGo: MainCmds::analysis
#include "stream_bufs.h"

namespace baduk {
namespace {

constexpr const char* kLogTag = "KataGo";

// KataGo's main loop is written for a desktop-sized stack. Android threads get about 1 MB by default.
constexpr std::size_t kEngineStackBytes = 8u * 1024u * 1024u;

// Points std::cin / std::cout / std::cerr at our buffers for as long as it lives.
class StreamRedirect {
 public:
  StreamRedirect(std::streambuf& input, std::streambuf& output, std::streambuf& log)
      : oldInput_(std::cin.rdbuf(&input)), oldOutput_(std::cout.rdbuf(&output)), oldLog_(std::cerr.rdbuf(&log)) {
    std::cin.clear();  // a previous run ended with end-of-file; forget that
  }
  ~StreamRedirect() {
    std::cout.flush();
    std::cerr.flush();
    std::cin.rdbuf(oldInput_);
    std::cout.rdbuf(oldOutput_);
    std::cerr.rdbuf(oldLog_);
  }

 private:
  std::streambuf* oldInput_;
  std::streambuf* oldOutput_;
  std::streambuf* oldLog_;
};

}  // namespace

EngineHost& EngineHost::instance() {
  static EngineHost host;
  return host;
}

bool EngineHost::start(const std::string& configPath, const std::string& modelPath) {
  std::lock_guard<std::mutex> lock(mutex_);
  if (running_) return false;

  configPath_ = configPath;
  modelPath_ = modelPath;
  lastError_.clear();
  requests_.reset();
  responses_.reset();
  logs_.reset();

  pthread_attr_t attributes;
  pthread_attr_init(&attributes);
  pthread_attr_setstacksize(&attributes, kEngineStackBytes);
  pthread_attr_setdetachstate(&attributes, PTHREAD_CREATE_DETACHED);
  pthread_t thread;
  const int result = pthread_create(&thread, &attributes, &EngineHost::threadMain, this);
  pthread_attr_destroy(&attributes);

  if (result != 0) {
    lastError_ = "Could not create the engine thread";
    return false;
  }
  running_ = true;
  return true;
}

void* EngineHost::threadMain(void* self) {
  static_cast<EngineHost*>(self)->run();
  return nullptr;
}

void EngineHost::run() {
  std::string error;
  {
    QueueInputBuf input(requests_);
    LineSinkBuf output([this](std::string&& line) { responses_.push(std::move(line)); });
    LineSinkBuf log([this](std::string&& line) {
      __android_log_write(ANDROID_LOG_INFO, kLogTag, line.c_str());
      logs_.push(std::move(line));
    });
    {
      StreamRedirect redirect(input, output, log);
      try {
        // Same as running:  katago analysis -config <file> -model <file> -quit-without-waiting
        const std::vector<std::string> args = {"analysis", "-config", configPath_, "-model", modelPath_,
                                               "-quit-without-waiting"};
        const int exitCode = MainCmds::analysis(args);
        if (exitCode != 0) error = "KataGo stopped with exit code " + std::to_string(exitCode);
      } catch (const std::exception& e) {
        error = e.what();
      } catch (...) {
        error = "KataGo stopped with an unknown error";
      }
    }
    output.flushPartialLine();
    log.flushPartialLine();
  }

  if (!error.empty()) __android_log_write(ANDROID_LOG_ERROR, kLogTag, error.c_str());
  {
    std::lock_guard<std::mutex> lock(mutex_);
    lastError_ = error;
    running_ = false;
  }
  requests_.close();
  responses_.close();
  logs_.close();
}

bool EngineHost::send(const std::string& line) {
  std::lock_guard<std::mutex> lock(mutex_);
  if (!running_) return false;
  requests_.push(line);
  return true;
}

bool EngineHost::readResponse(std::string& line) { return responses_.pop(line); }

bool EngineHost::readLog(std::string& line) { return logs_.pop(line); }

void EngineHost::requestStop() { requests_.close(); }

bool EngineHost::isRunning() {
  std::lock_guard<std::mutex> lock(mutex_);
  return running_;
}

std::string EngineHost::lastError() {
  std::lock_guard<std::mutex> lock(mutex_);
  return lastError_;
}

}  // namespace baduk
