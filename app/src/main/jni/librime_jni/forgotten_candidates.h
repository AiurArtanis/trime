#pragma once
#include <rime_api.h>
#include <string>

namespace astra {
void InstallForgottenFilter(const std::string& store);
bool ForgetCandidate(RimeSessionId id, size_t index, bool global,
                     const std::string& expected);
}
