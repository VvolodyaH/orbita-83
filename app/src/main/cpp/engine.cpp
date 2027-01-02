#include "llama.h"
#include <vector>
#include <atomic>
static std::atomic<bool> interrupted(false);
#include <string>
#include <cstdio>
static int threadCount=2;
static llama_model *m;
static llama_context *c;
static bool load(const char* path){
 static bool init=false;if(!init){llama_backend_init();init=true;}
 auto p=llama_model_default_params();p.n_gpu_layers=0;
 m=llama_model_load_from_file(path,p);if(!m)return false;
 auto cp=llama_context_default_params();cp.n_ctx=512;cp.n_batch=512;cp.n_ubatch=256;cp.n_threads=threadCount;cp.n_threads_batch=threadCount;
 c=llama_init_from_model(m,cp);if(!c){llama_model_free(m);m=nullptr;}return c;
}
static void release(){if(c)llama_free(c);if(m)llama_model_free(m);m=nullptr;c=nullptr;}
static std::string ask(std::string text,bool roles=true,bool mother=false){
 if(!c)return "";
 auto v=llama_model_get_vocab(m);
 llama_memory_clear(llama_get_memory(c),true);
 std::string prompt=R"(<|im_start|>system
Extract the parties of the reported attack as JSON only. "attacker": copy ALL named actors carrying out the attack as one string using the headline's wording. No attacker named means null. Never guess based on a place, weapon or launch origin. "target": attacked country or group, null if unknown. In passive voice the attacker follows "by". A place after "from" is not an attacker.<|im_end|>
<|im_start|>user
)"+text+"<|im_end|>\n<|im_start|>assistant\n<think>\n\n</think>\n\n";
 if(!roles){
 prompt=R"(<|im_start|>system
Classify English headlines. Output only a JSON object. Set attack true only for an actual physical military attack reported to have happened. For threats, plans, denials, accidents, cyberattacks, unrelated news or unexplained explosions output {"attack":false}. For an attack extract the location HIT, never the attacker or launch origin. Use English proper names and null for a missing city. Never put a country in city. Format: {"attack":true,"country":"target nation","city":"target city","type":"weapon or attack type"}.<|im_end|>
<|im_start|>user
)"+text+"<|im_end|>\n<|im_start|>assistant\n<think>\n\n</think>\n\n";
 if(text.find(" from ")!=std::string::npos)prompt=R"(<|im_start|>system
Analyze event roles in the headline. Return a JSON object in this order: origin (launch city), city (impact city), country (nation of the impact city), attack (boolean, true only if a military attack happened), type (weapon). Use null for unknowns.<|im_end|>
<|im_start|>user
)"+text+"<|im_end|>\n<|im_start|>assistant\n<think>\n\n</think>\n\n";
 }
 std::string grammar;
 if(mother){
  auto split=text.find('|');
  if(split==std::string::npos)return "";
  grammar=text.substr(split+1);
  prompt="<|im_start|>system\nYou are MOTHER, the precise onboard computer of Orbita. Write one concise operational notice in natural English. Stay factual. No greetings or numbers.<|im_end|>\n<|im_start|>user\n"+text.substr(0,split)+"<|im_end|>\n<|im_start|>assistant\n<think>\n\n</think>\n\n";
 }
 std::vector<llama_token> ids(512);
 int n=llama_tokenize(v,prompt.data(),prompt.size(),ids.data(),512,false,true);
 if(n<1||n>395)return "";
 auto b=llama_batch_get_one(ids.data(),n);
 auto sm=llama_sampler_chain_init(llama_sampler_chain_default_params());
 if(mother){
  auto g=llama_sampler_init_grammar(v,grammar.c_str(),"root");
  if(!g){llama_sampler_free(sm);return "";}
  llama_sampler_chain_add(sm,g);
  llama_sampler_chain_add(sm,llama_sampler_init_dist(LLAMA_DEFAULT_SEED));
 }else llama_sampler_chain_add(sm,llama_sampler_init_greedy());
 std::string out;llama_token t;
 for(int i=0;i<(mother?48:115);i++){
 if(mother && interrupted.load())break;
 if(llama_decode(c,b)!=0)break;
 t=llama_sampler_sample(sm,c,-1); if(llama_vocab_is_eog(v,t))break;
 char buf[512];int len=llama_token_to_piece(v,t,buf,512,0,false);if(len<0)break;
 if(mother && out.empty() && std::string(buf,len).find_first_not_of(" \n\r\t")==std::string::npos){b=llama_batch_get_one(&t,1);continue;}
 out.append(buf,len);
 if(mother && out.find_first_of(".?!\n")!=std::string::npos)break;
 if(out.find('}')!=std::string::npos)break;
 b=llama_batch_get_one(&t,1);
 }
 llama_sampler_free(sm);
 if(mother)return out;
 auto start=out.find('{');
 if(start!=std::string::npos && out.find('}')!=std::string::npos)return out.substr(start);
 return R"({"attack":null})";
}
#ifdef __ANDROID__
#include <jni.h>
extern "C" JNIEXPORT void JNICALL Java_it_orbita_terminal_Qwen_interrupt(JNIEnv*,jclass,jboolean flag){interrupted.store(flag);}
extern "C" JNIEXPORT jboolean JNICALL Java_it_orbita_terminal_Qwen_load(JNIEnv* e,jclass,jstring s,jint threads){auto p=e->GetStringUTFChars(s,0);threadCount=threads;bool ok=load(p);e->ReleaseStringUTFChars(s,p);return ok;}
extern "C" JNIEXPORT void JNICALL Java_it_orbita_terminal_Qwen_close(JNIEnv*,jclass){release();}
extern "C" JNIEXPORT jbyteArray JNICALL Java_it_orbita_terminal_Qwen_run(JNIEnv* e,jclass,jbyteArray a,jboolean roles){std::string s(e->GetArrayLength(a),' ');e->GetByteArrayRegion(a,0,s.size(),(jbyte*)s.data());auto r=ask(s,roles);auto b=e->NewByteArray(r.size());e->SetByteArrayRegion(b,0,r.size(),(jbyte*)r.data());return b;}
extern "C" JNIEXPORT jbyteArray JNICALL Java_it_orbita_terminal_Qwen_message(JNIEnv* e,jclass,jbyteArray a){std::string s(e->GetArrayLength(a),' ');e->GetByteArrayRegion(a,0,s.size(),(jbyte*)s.data());auto r=ask(s,false,true);auto b=e->NewByteArray(r.size());e->SetByteArrayRegion(b,0,r.size(),(jbyte*)r.data());return b;}
#else
int main(int argc,char**argv){if(!load("qwen.gguf"))return 1;for(int i=1;i<argc;i++)puts(ask(argv[i],true,std::string(argv[i]).find("|")!=std::string::npos).c_str());release();}
#endif
