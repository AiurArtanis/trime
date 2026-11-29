#include "forgotten_candidates.h"

#include <rime/candidate.h>
#include <rime/context.h>
#include <rime/engine.h>
#include <rime/filter.h>
#include <rime/menu.h>
#include <rime/schema.h>
#include <rime/service.h>
#include <rime/translation.h>

#include <cerrno>
#include <cstdio>
#include <fstream>
#include <iomanip>
#include <map>
#include <set>

namespace astra {
namespace {
using namespace rime;
using Words = std::set<std::string>;
std::map<std::string, Words> forgotten;
std::string path;
bool writable;
constexpr char kFilter[] = "astra_forgotten_candidates";

class VisibleTranslation : public Translation {
 public:
  VisibleTranslation(an<Translation> inner, const Words& words)
      : inner_(inner), words_(words) { Skip(); }
  an<Candidate> Peek() override { return inner_->Peek(); }
  bool Next() override {
    inner_->Next();
    Skip();
    return !exhausted();
  }
 private:
  void Skip() {
    while (!inner_->exhausted()) {
      const auto cand = inner_->Peek();
      if (!cand || !words_.count(cand->text())) break;
      inner_->Next();
    }
    set_exhausted(inner_->exhausted());
  }
  an<Translation> inner_;
  const Words& words_;
};

class ForgottenFilter : public Filter {
 public:
  using Filter::Filter;
  an<Translation> Apply(an<Translation> input, CandidateList*) override {
    auto it = forgotten.find(engine_->schema()->schema_id());
    if (it == forgotten.end() || it->second.empty()) return input;
    return New<VisibleTranslation>(input, it->second);
  }
};

// Decorate the runtime schema only. Config::SetItem uses copy-on-write;
// deployed files and the original loader's shared ConfigData stay untouched.
class RuntimeSchema : public SchemaComponent {
 public:
  using SchemaComponent::SchemaComponent;
  Config* Create(const std::string& id) override {
    std::unique_ptr<Config> source(SchemaComponent::Create(id));
    if (!source || !source->IsMap("engine")) return source.release();
    auto config = std::make_unique<Config>();
    config->SetItem("", source->GetItem(""));
    config->SetString("engine/filters/@next", kFilter);
    return config.release();
  }
};

bool Remember(const std::string& schema, const std::string& text) {
  if (!writable) return false;
  auto& words = forgotten[schema];
  if (words.count(text)) return true;
  const auto tmp = path + ".tmp";
  std::ofstream out(tmp, std::ios::binary | std::ios::trunc);
  if (!out) return false;
  for (const auto& [id, entries] : forgotten)
    for (const auto& word : entries)
      out << std::quoted(id) << ' ' << std::quoted(word) << '\n';
  out << std::quoted(schema) << ' ' << std::quoted(text) << '\n';
  out.close();
  if (!out || std::rename(tmp.c_str(), path.c_str()) != 0) {
    std::remove(tmp.c_str());
    return false;
  }
  words.insert(text);
  return true;
}
}  // namespace

void InstallForgottenFilter(const std::string& store) {
  forgotten.clear();
  path = store;
  std::ifstream in(path, std::ios::binary);
  writable = in.is_open() || errno == ENOENT;
  if (in) {
    std::string id, word;
    while (in >> std::ws && in.peek() != std::char_traits<char>::eof()) {
      if (!(in >> std::quoted(id) >> std::quoted(word))) { writable = false; break; }
      forgotten[id].insert(word);
    }
    if (in.bad()) writable = false;
  }
  auto& registry = rime::Registry::instance();
  registry.Register(kFilter, new rime::Component<ForgottenFilter>);
  registry.Register("schema", new RuntimeSchema(rime::Config::Require("config")));
}

bool ForgetCandidate(RimeSessionId id, size_t index, bool global,
                     const std::string& expected) {
  auto session = rime::Service::instance().GetSession(id);
  if (!session || !session->schema()) return false;
  auto* ctx = session->context();
  if (!ctx || !ctx->HasMenu()) return false;
  auto& seg = ctx->composition().back();
  if (!global) {
    size_t size = session->schema()->page_size();
    if (!size || index >= size) return false;
    index += seg.selected_index / size * size;
  }
  auto candidate = seg.menu->GetCandidateAt(index);
  if (!candidate || candidate->text() != expected ||
      !Remember(session->schema()->schema_id(), expected)) return false;
  // Preserve ordinary unlearning as well as excluding read-only sources.
  ctx->DeleteCandidate(index);
  if (ctx->IsComposing()) ctx->RefreshNonConfirmedComposition();
  return true;
}
}  // namespace astra
