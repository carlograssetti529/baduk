// Runs KataGo's "analysis engine" inside the app's own process, on its own thread, and exchanges
// text lines with it. One engine at a time (KataGo uses the process-wide std::cin / std::cout).
//
// Protocol: one JSON object per line in each direction, as described in
// third_party/KataGo/docs/Analysis_Engine.md.
#pragma once

#include <mutex>
#include <string>

#include "line_queue.h"

namespace baduk {

class EngineHost {
 public:
  static EngineHost& instance();

  // Starts the engine with a KataGo config file and a neural-network file.
  // Returns false if an engine is already running or the thread could not be created.
  bool start(const std::string& configPath, const std::string& modelPath);

  // Sends one request line. Returns false if the engine is not running.
  bool send(const std::string& line);

  // Waits for the next response line. Returns false once the engine has stopped and everything was read.
  bool readResponse(std::string& line);

  // Waits for the next log line (what KataGo prints to std::cerr). Same end condition as readResponse.
  bool readLog(std::string& line);

  // Ends KataGo's input. KataGo then stops searching, frees the network and its thread finishes.
  void requestStop();

  bool isRunning();

  // Why the last run ended: empty after a normal stop, otherwise the error text.
  std::string lastError();

 private:
  EngineHost() = default;
  static void* threadMain(void* self);
  void run();

  std::mutex mutex_;
  bool running_ = false;
  std::string configPath_;
  std::string modelPath_;
  std::string lastError_;
  LineQueue requests_;
  LineQueue responses_;
  LineQueue logs_{2000};  // old log lines are dropped if nobody reads them
};

}  // namespace baduk
