#include "Tools.h"
#include <dlfcn.h>
#include <cstring>
#include <cstdint>
#include <string>

namespace Tools {

    // Garanta que a assinatura seja EXATAMENTE a mesma do header
    uintptr_t GetBaseAddress(const char *name) {
        Dl_info info;
        // Lógica de implementação
        if (dladdr((void*)GetBaseAddress, &info)) {
            if (info.dli_fname && strcmp(info.dli_fname, name) == 0) {
                return (uintptr_t)info.dli_fbase;
            }
        }
        return 0;
    }

    bool IsPtrValid(void *addr) {
        if (!addr) return false;
        uintptr_t ptr = (uintptr_t)addr;
        // Verificação simples de faixa de memória válida
        return ptr > 0x1000 && ptr < 0x7FFFFFFFFFFF;
    }

    // Implemente as outras funções declaradas no header (Hook, Read, Write, etc.)
    // Se elas estiverem faltando no .cpp, o erro será o mesmo para elas.
    
}
