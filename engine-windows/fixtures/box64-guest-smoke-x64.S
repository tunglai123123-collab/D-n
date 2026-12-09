/* Linux x86-64 guest with no dynamic loader or C library dependency. */
.section .rodata
message:
    .ascii "tung-player-box64-smoke-ok\n"
.set message_length, . - message

.text
.globl _start
_start:
    movl $1, %eax                  /* write */
    movl $1, %edi                  /* stdout */
    leaq message(%rip), %rsi
    movl $message_length, %edx
    syscall
    xorl %edi, %edi
    cmpq $message_length, %rax
    setne %dil
    movl $60, %eax                 /* exit with status 1 on short write */
    syscall
    ud2

.section .note.GNU-stack,"",@progbits
